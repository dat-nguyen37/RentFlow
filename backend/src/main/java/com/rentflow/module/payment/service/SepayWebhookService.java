package com.rentflow.module.payment.service;

import com.rentflow.common.exception.BusinessException;
import com.rentflow.common.exception.ErrorCode;
import com.rentflow.config.SepayProperties;
import com.rentflow.infrastructure.metrics.RentFlowMetrics;
import com.rentflow.module.billing.domain.Invoice;
import com.rentflow.module.billing.domain.InvoiceStatus;
import com.rentflow.module.billing.repository.InvoiceRepository;
import com.rentflow.module.billing.service.InvoiceCalculationService;
import com.rentflow.module.building.domain.Building;
import com.rentflow.module.building.repository.BuildingRepository;
import com.rentflow.module.notification.domain.InAppNotification;
import com.rentflow.module.notification.domain.NotificationType;
import com.rentflow.module.notification.repository.InAppNotificationRepository;
import com.rentflow.module.payment.domain.PaymentMethod;
import com.rentflow.module.payment.domain.PaymentTransaction;
import com.rentflow.module.payment.dto.SepayWebhookPayload;
import com.rentflow.module.payment.dto.SepayWebhookResult;
import com.rentflow.module.payment.repository.PaymentTransactionRepository;
import com.rentflow.security.UserPrincipal;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Handles SePay bank transfer webhooks for automatic VietQR invoice reconciliation.
 * Protected by API Key validation, Redis distributed lock, unique transactionRef idempotency,
 * and JPA @Version optimistic locking on Invoice.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SepayWebhookService {

    private static final Pattern INVOICE_CODE_PATTERN =
            Pattern.compile("(INV-\\d{6}-[A-Z0-9]{4,})", Pattern.CASE_INSENSITIVE);
    private static final String SEPAY_LOCK_PREFIX = "rentflow:lock:sepay:";
    private static final Duration LOCK_TTL = Duration.ofSeconds(30);

    private final SepayProperties sepayProperties;
    private final InvoiceRepository invoiceRepository;
    private final BuildingRepository buildingRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final InAppNotificationRepository notificationRepository;
    private final InvoiceCalculationService invoiceCalculationService;
    private final StringRedisTemplate stringRedisTemplate;
    private final TransactionTemplate transactionTemplate;
    private final RentFlowMetrics rentFlowMetrics;

    public SepayWebhookResult processWebhook(String authorizationHeader, SepayWebhookPayload payload) {
        verifyApiKey(authorizationHeader);
        return reconcileTransfer(payload);
    }

    public SepayWebhookResult simulateForInvoice(UUID invoiceId, BigDecimal amountOverride, UserPrincipal principal) {
        Invoice invoice = invoiceCalculationService.requireInvoiceForManage(invoiceId, principal);
        BigDecimal remaining = invoice.getTotalAmount().subtract(invoice.getPaidAmount())
                .max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        BigDecimal amount = (amountOverride != null && amountOverride.compareTo(BigDecimal.ZERO) > 0)
                ? amountOverride.setScale(2, RoundingMode.HALF_UP)
                : remaining;

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "Hóa đơn này đã được thanh toán đủ");
        }

        Building building = buildingRepository.findById(invoice.getBuildingId()).orElse(null);
        long fakeSepayId = System.currentTimeMillis() + ThreadLocalRandom.current().nextInt(100, 999);
        SepayWebhookPayload simulated = new SepayWebhookPayload(
                fakeSepayId,
                building != null && building.getBankCode() != null ? building.getBankCode() : "MB",
                OffsetDateTime.now().toString(),
                building != null ? building.getBankAccountNumber() : "0000000000",
                invoice.getInvoiceCode(),
                "SEPAY SIMULATED " + invoice.getInvoiceCode(),
                "in",
                amount,
                null,
                null,
                "SIM-" + fakeSepayId,
                "Giả lập webhook SePay trên môi trường dev"
        );
        return reconcileTransfer(simulated);
    }

    public SepayWebhookResult reconcileTransfer(SepayWebhookPayload payload) {
        if (payload == null) {
            return new SepayWebhookResult(false, "IGNORED", null, BigDecimal.ZERO, "Payload trống");
        }
        if (!"in".equalsIgnoreCase(payload.transferType())) {
            return new SepayWebhookResult(true, "IGNORED", null, BigDecimal.ZERO, "Bỏ qua giao dịch không phải tiền vào");
        }
        if (payload.transferAmount() == null || payload.transferAmount().compareTo(BigDecimal.ZERO) <= 0) {
            return new SepayWebhookResult(true, "IGNORED", null, BigDecimal.ZERO, "Số tiền giao dịch không hợp lệ");
        }

        String invoiceCode = extractInvoiceCode(payload);
        if (invoiceCode == null) {
            log.info("SePay webhook id={} ignored: no RentFlow invoice code found in content '{}'",
                    payload.id(), payload.content());
            return new SepayWebhookResult(true, "NOT_FOUND", null, BigDecimal.ZERO,
                    "Không tìm thấy mã hóa đơn RentFlow trong nội dung chuyển khoản");
        }

        String sepayRef = buildTransactionRef(payload);
        String lockKey = SEPAY_LOCK_PREFIX + sepayRef;
        String lockToken = UUID.randomUUID().toString();

        if (!tryAcquireLock(lockKey, lockToken)) {
            return new SepayWebhookResult(true, "DUPLICATE", invoiceCode, BigDecimal.ZERO,
                    "Giao dịch đang được xử lý bởi yêu cầu khác");
        }

        try {
            return transactionTemplate.execute(status ->
                    applyReconciliationInsideTx(invoiceCode, sepayRef, payload)
            );
        } finally {
            releaseLock(lockKey, lockToken);
        }
    }

    private SepayWebhookResult applyReconciliationInsideTx(
            String invoiceCode,
            String sepayRef,
            SepayWebhookPayload payload
    ) {
        if (paymentTransactionRepository.existsByTransactionRef(sepayRef)) {
            log.info("SePay webhook {} already processed (idempotent skip)", sepayRef);
            return new SepayWebhookResult(true, "DUPLICATE", invoiceCode, BigDecimal.ZERO,
                    "Giao dịch SePay này đã được gạch nợ trước đó");
        }

        Invoice invoice = invoiceRepository.findByInvoiceCodeIgnoreCase(invoiceCode).orElse(null);
        if (invoice == null) {
            return new SepayWebhookResult(true, "NOT_FOUND", invoiceCode, BigDecimal.ZERO,
                    "Không tìm thấy hóa đơn " + invoiceCode);
        }

        if (invoice.getStatus() == InvoiceStatus.DRAFT
                || invoice.getStatus() == InvoiceStatus.VOID
                || invoice.getStatus() == InvoiceStatus.PAID) {
            return new SepayWebhookResult(true, "IGNORED", invoice.getInvoiceCode(), BigDecimal.ZERO,
                    "Hóa đơn " + invoice.getInvoiceCode() + " đang ở trạng thái " + invoice.getStatus());
        }

        BigDecimal amount = payload.transferAmount().setScale(2, RoundingMode.HALF_UP);
        BigDecimal newPaid = invoice.getPaidAmount().add(amount).setScale(2, RoundingMode.HALF_UP);
        OffsetDateTime now = OffsetDateTime.now();

        invoice.setPaidAmount(newPaid);
        if (newPaid.compareTo(invoice.getTotalAmount()) >= 0) {
            invoice.setStatus(InvoiceStatus.PAID);
            invoice.setPaidAt(now);
        } else {
            invoice.setStatus(InvoiceStatus.PARTIALLY_PAID);
        }
        invoiceRepository.saveAndFlush(invoice);

        UUID recorderId = buildingRepository.findById(invoice.getBuildingId())
                .map(Building::getOwnerId)
                .orElse(invoice.getTenantUserId());

        String notes = String.format("Tự động gạch nợ qua SePay (%s)%s",
                payload.gateway() != null ? payload.gateway() : "Bank",
                payload.referenceCode() != null ? " • Ref: " + payload.referenceCode() : "");

        paymentTransactionRepository.save(PaymentTransaction.builder()
                .invoiceId(invoice.getId())
                .buildingId(invoice.getBuildingId())
                .amount(amount)
                .paymentMethod(PaymentMethod.VIETQR)
                .transactionRef(sepayRef)
                .paidAt(now)
                .recordedBy(recorderId)
                .notes(notes)
                .build());

        // Notify both Tenant and Landlord
        String amtLabel = amount.setScale(0, RoundingMode.HALF_UP) + " đ";
        notificationRepository.save(InAppNotification.builder()
                .userId(invoice.getTenantUserId())
                .type(NotificationType.PAYMENT_RECEIVED)
                .title("Thanh toán VietQR tự động thành công (" + invoice.getInvoiceCode() + ")")
                .content("Hệ thống SePay đã tự động ghi nhận " + amtLabel + " cho hóa đơn kỳ "
                        + invoice.getBillingMonth() + ". Trạng thái: " + invoice.getStatus().name() + ".")
                .referenceType("INVOICE")
                .referenceId(invoice.getId())
                .build());

        if (!recorderId.equals(invoice.getTenantUserId())) {
            notificationRepository.save(InAppNotification.builder()
                    .userId(recorderId)
                    .type(NotificationType.PAYMENT_RECEIVED)
                    .title("Tiền về tự động qua SePay — " + invoice.getInvoiceCode())
                    .content("Nhận tự động " + amtLabel + " qua " + (payload.gateway() != null ? payload.gateway() : "VietQR")
                            + " cho hóa đơn " + invoice.getInvoiceCode() + ".")
                    .referenceType("INVOICE")
                    .referenceId(invoice.getId())
                    .build());
        }

        rentFlowMetrics.recordPaymentRecorded(PaymentMethod.VIETQR);
        log.info("SePay auto-reconciled invoice {} with amount {} (ref={})",
                invoice.getInvoiceCode(), amount, sepayRef);

        return new SepayWebhookResult(
                true,
                "PROCESSED",
                invoice.getInvoiceCode(),
                amount,
                "Đã tự động gạch nợ " + amtLabel + " cho hóa đơn " + invoice.getInvoiceCode()
        );
    }

    private void verifyApiKey(String authorizationHeader) {
        if (!sepayProperties.isEnabled()) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "Tích hợp SePay Webhook đang bị tắt");
        }
        String expectedKey = sepayProperties.getApiKey();
        if (expectedKey == null || expectedKey.isBlank()) {
            return;
        }
        if (authorizationHeader == null || authorizationHeader.isBlank()) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Thiếu header Authorization Apikey của SePay");
        }
        String provided = authorizationHeader.trim();
        if (provided.regionMatches(true, 0, "Apikey ", 0, 7)) {
            provided = provided.substring(7).trim();
        } else if (provided.regionMatches(true, 0, "Bearer ", 0, 7)) {
            provided = provided.substring(7).trim();
        }
        if (!MessageDigest.isEqual(
                expectedKey.getBytes(StandardCharsets.UTF_8),
                provided.getBytes(StandardCharsets.UTF_8)
        )) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "SePay Webhook API Key không hợp lệ");
        }
    }

    private String extractInvoiceCode(SepayWebhookPayload payload) {
        String combined = String.join(" ",
                payload.code() != null ? payload.code() : "",
                payload.content() != null ? payload.content() : "",
                payload.description() != null ? payload.description() : ""
        );
        Matcher matcher = INVOICE_CODE_PATTERN.matcher(combined);
        return matcher.find() ? matcher.group(1).toUpperCase() : null;
    }

    private String buildTransactionRef(SepayWebhookPayload payload) {
        if (payload.id() != null) {
            return "SEPAY-" + payload.id();
        }
        if (payload.referenceCode() != null && !payload.referenceCode().isBlank()) {
            return "SEPAY-" + payload.referenceCode().trim();
        }
        return "SEPAY-" + UUID.randomUUID();
    }

    private boolean tryAcquireLock(String key, String token) {
        try {
            Boolean ok = stringRedisTemplate.opsForValue().setIfAbsent(key, token, LOCK_TTL);
            return Boolean.TRUE.equals(ok);
        } catch (Exception ex) {
            log.debug("Redis lock unavailable for SePay webhook {}, falling back to DB check", key);
            return true;
        }
    }

    private void releaseLock(String key, String token) {
        try {
            if (Objects.equals(stringRedisTemplate.opsForValue().get(key), token)) {
                stringRedisTemplate.delete(key);
            }
        } catch (Exception ignored) {
            // Ignore
        }
    }
}
