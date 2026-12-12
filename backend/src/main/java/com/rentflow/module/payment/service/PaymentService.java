package com.rentflow.module.payment.service;

import com.rentflow.common.exception.BusinessException;
import com.rentflow.common.exception.ErrorCode;
import com.rentflow.infrastructure.metrics.RentFlowMetrics;
import com.rentflow.module.auth.domain.User;
import com.rentflow.module.auth.repository.UserRepository;
import com.rentflow.module.billing.domain.Invoice;
import com.rentflow.module.billing.domain.InvoiceStatus;
import com.rentflow.module.billing.repository.InvoiceRepository;
import com.rentflow.module.billing.service.InvoiceCalculationService;
import com.rentflow.module.notification.domain.InAppNotification;
import com.rentflow.module.notification.domain.NotificationType;
import com.rentflow.module.notification.repository.InAppNotificationRepository;
import com.rentflow.module.payment.domain.PaymentTransaction;
import com.rentflow.module.payment.dto.PaymentTransactionResponse;
import com.rentflow.module.payment.dto.RecordPaymentRequest;
import com.rentflow.module.payment.repository.PaymentTransactionRepository;
import com.rentflow.security.UserPrincipal;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentTransactionRepository paymentTransactionRepository;
    private final InvoiceRepository invoiceRepository;
    private final InvoiceCalculationService invoiceCalculationService;
    private final UserRepository userRepository;
    private final InAppNotificationRepository notificationRepository;
    private final RentFlowMetrics rentFlowMetrics;

    @Transactional
    public PaymentTransactionResponse recordPayment(
            UUID invoiceId,
            RecordPaymentRequest request,
            UserPrincipal principal
    ) {
        Invoice invoice = invoiceCalculationService.requireInvoiceForManage(invoiceId, principal);
        if (invoice.getStatus() == InvoiceStatus.DRAFT || invoice.getStatus() == InvoiceStatus.VOID) {
            throw new BusinessException(
                    ErrorCode.INVALID_REQUEST,
                    "Chỉ có thể ghi nhận thanh toán cho hóa đơn đã phát hành"
            );
        }
        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "Hóa đơn này đã được thanh toán đầy đủ");
        }

        BigDecimal amount = request.amount().setScale(2, RoundingMode.HALF_UP);
        BigDecimal newPaid = invoice.getPaidAmount().add(amount).setScale(2, RoundingMode.HALF_UP);
        OffsetDateTime now = OffsetDateTime.now();

        invoice.setPaidAmount(newPaid);
        if (newPaid.compareTo(invoice.getTotalAmount()) >= 0) {
            invoice.setStatus(InvoiceStatus.PAID);
            invoice.setPaidAt(now);
        } else {
            invoice.setStatus(InvoiceStatus.PARTIALLY_PAID);
        }
        // Optimistic Locking (@Version on Invoice) prevents double-payment races.
        invoiceRepository.saveAndFlush(invoice);

        PaymentTransaction tx = PaymentTransaction.builder()
                .invoiceId(invoice.getId())
                .buildingId(invoice.getBuildingId())
                .amount(amount)
                .paymentMethod(request.paymentMethod())
                .transactionRef(trimToNull(request.transactionRef()))
                .paidAt(now)
                .recordedBy(principal.getId())
                .notes(trimToNull(request.notes()))
                .build();
        PaymentTransaction saved = paymentTransactionRepository.save(tx);
        rentFlowMetrics.recordPaymentRecorded(request.paymentMethod());

        notificationRepository.save(InAppNotification.builder()
                .userId(invoice.getTenantUserId())
                .type(NotificationType.PAYMENT_RECEIVED)
                .title("Đã ghi nhận thanh toán hóa đơn " + invoice.getInvoiceCode())
                .content("Chủ trọ đã xác nhận nhận " + amount.setScale(0, RoundingMode.HALF_UP)
                        + " đ cho hóa đơn kỳ " + invoice.getBillingMonth() + ".")
                .referenceType("INVOICE")
                .referenceId(invoice.getId())
                .build());

        User recorder = userRepository.findById(principal.getId()).orElse(null);
        return toResponse(saved, recorder);
    }

    @Transactional(readOnly = true)
    public List<PaymentTransactionResponse> listInvoicePayments(UUID invoiceId, UserPrincipal principal) {
        invoiceCalculationService.requireInvoiceForManage(invoiceId, principal);
        List<PaymentTransaction> list = paymentTransactionRepository.findByInvoiceIdOrderByPaidAtDesc(invoiceId);
        if (list.isEmpty()) {
            return List.of();
        }
        Set<UUID> userIds = list.stream().map(PaymentTransaction::getRecordedBy).collect(Collectors.toSet());
        Map<UUID, User> usersById = userRepository.findAllById(userIds)
                .stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));

        return list.stream()
                .map(tx -> toResponse(tx, usersById.get(tx.getRecordedBy())))
                .toList();
    }

    private PaymentTransactionResponse toResponse(PaymentTransaction tx, User recorder) {
        return new PaymentTransactionResponse(
                tx.getId(),
                tx.getInvoiceId(),
                tx.getBuildingId(),
                tx.getAmount(),
                tx.getPaymentMethod(),
                tx.getTransactionRef(),
                tx.getPaidAt(),
                tx.getRecordedBy(),
                recorder != null ? recorder.getFullName() : "—",
                tx.getNotes()
        );
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
