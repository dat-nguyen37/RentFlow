package com.rentflow.module.notification.service;

import com.rentflow.common.port.EmailNotificationPort;
import com.rentflow.module.auth.domain.User;
import com.rentflow.module.auth.repository.UserRepository;
import com.rentflow.module.billing.domain.Invoice;
import com.rentflow.module.billing.domain.InvoiceStatus;
import com.rentflow.module.billing.repository.InvoiceRepository;
import com.rentflow.module.contract.domain.Contract;
import com.rentflow.module.contract.domain.ContractStatus;
import com.rentflow.module.contract.repository.ContractRepository;
import com.rentflow.module.notification.domain.InAppNotification;
import com.rentflow.module.notification.domain.NotificationType;
import com.rentflow.module.notification.repository.InAppNotificationRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Daily automation cron job (runs at 08:00 Asia/Ho_Chi_Minh) protected by Redis deduplication keys:
 * 1. Remind tenants 3 days before invoice due date.
 * 2. Mark overdue invoices as OVERDUE and send overdue warning.
 * 3. Remind tenants & landlords 30 days before contract expiration.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DailyAutomationScheduler {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Duration DEDUP_TTL = Duration.ofHours(25);

    private final InvoiceRepository invoiceRepository;
    private final ContractRepository contractRepository;
    private final UserRepository userRepository;
    private final InAppNotificationRepository notificationRepository;
    private final EmailNotificationPort emailNotificationPort;
    private final StringRedisTemplate stringRedisTemplate;

    @Scheduled(cron = "${app.automation.daily-cron:0 0 8 * * *}", zone = "Asia/Ho_Chi_Minh")
    @Transactional
    public void runDailyChecks() {
        LocalDate today = LocalDate.now();
        int remindersSent = processInvoiceReminders(today);
        int overdueSent = processOverdueInvoices(today);
        int expiringSent = processExpiringContracts(today);

        if (remindersSent > 0 || overdueSent > 0 || expiringSent > 0) {
            log.info(
                    "DailyAutomationScheduler completed for {}: reminders={}, overdue={}, expiringContracts={}",
                    today, remindersSent, overdueSent, expiringSent
            );
        }
    }

    public int processInvoiceReminders(LocalDate today) {
        LocalDate targetDueDate = today.plusDays(3);
        List<Invoice> candidates = invoiceRepository.findAll().stream()
                .filter(i -> i.getStatus() == InvoiceStatus.ISSUED || i.getStatus() == InvoiceStatus.PARTIALLY_PAID)
                .filter(i -> targetDueDate.equals(i.getDueDate()))
                .toList();

        int count = 0;
        for (Invoice inv : candidates) {
            if (!acquireDedupLock("invoice-due-3d", inv.getId(), today)) {
                continue;
            }
            BigDecimal remaining = inv.getTotalAmount().subtract(inv.getPaidAmount())
                    .max(BigDecimal.ZERO).setScale(0, RoundingMode.HALF_UP);
            String title = "Nhắc đóng tiền hóa đơn " + inv.getInvoiceCode() + " (còn 3 ngày)";
            String body = "Hóa đơn kỳ " + inv.getBillingMonth() + " còn phải thanh toán "
                    + remaining + " đ. Hạn thanh toán: " + inv.getDueDate().format(DATE_FMT) + ".";

            saveNotification(inv.getTenantUserId(), NotificationType.PAYMENT_REMINDER, title, body, "INVOICE", inv.getId());
            sendEmailToUser(inv.getTenantUserId(), "[RentFlow] " + title, "<p>" + body + "</p>");
            count++;
        }
        return count;
    }

    public int processOverdueInvoices(LocalDate today) {
        List<Invoice> overdueList = invoiceRepository.findAll().stream()
                .filter(i -> i.getStatus() == InvoiceStatus.ISSUED || i.getStatus() == InvoiceStatus.PARTIALLY_PAID)
                .filter(i -> i.getDueDate().isBefore(today))
                .toList();

        int count = 0;
        for (Invoice inv : overdueList) {
            inv.setStatus(InvoiceStatus.OVERDUE);
            invoiceRepository.save(inv);

            if (!acquireDedupLock("invoice-overdue", inv.getId(), today)) {
                continue;
            }
            BigDecimal remaining = inv.getTotalAmount().subtract(inv.getPaidAmount())
                    .max(BigDecimal.ZERO).setScale(0, RoundingMode.HALF_UP);
            String title = "Cảnh báo quá hạn hóa đơn " + inv.getInvoiceCode();
            String body = "Hóa đơn kỳ " + inv.getBillingMonth() + " đã quá hạn ngày "
                    + inv.getDueDate().format(DATE_FMT) + ". Số tiền còn nợ: " + remaining + " đ.";

            saveNotification(inv.getTenantUserId(), NotificationType.PAYMENT_REMINDER, title, body, "INVOICE", inv.getId());
            sendEmailToUser(inv.getTenantUserId(), "[RentFlow] " + title, "<p>" + body + "</p>");
            count++;
        }
        return count;
    }

    public int processExpiringContracts(LocalDate today) {
        LocalDate targetEndDate = today.plusDays(30);
        List<Contract> expiring = contractRepository.findAll().stream()
                .filter(c -> c.getStatus() == ContractStatus.ACTIVE)
                .filter(c -> targetEndDate.equals(c.getEndDate()))
                .toList();

        int count = 0;
        for (Contract contract : expiring) {
            if (!acquireDedupLock("contract-expiring-30d", contract.getId(), today)) {
                continue;
            }
            String title = "Hợp đồng " + contract.getContractCode() + " sắp hết hạn sau 30 ngày";
            String body = "Hợp đồng thuê phòng mã " + contract.getContractCode()
                    + " sẽ hết hạn vào ngày " + contract.getEndDate().format(DATE_FMT)
                    + ". Vui lòng trao đổi gia hạn hoặc chuẩn bị thủ tục thanh lý.";

            saveNotification(contract.getTenantUserId(), NotificationType.CONTRACT_EXPIRING, title, body, "CONTRACT", contract.getId());
            saveNotification(contract.getLandlordUserId(), NotificationType.CONTRACT_EXPIRING, title, body, "CONTRACT", contract.getId());
            sendEmailToUser(contract.getTenantUserId(), "[RentFlow] " + title, "<p>" + body + "</p>");
            sendEmailToUser(contract.getLandlordUserId(), "[RentFlow] " + title, "<p>" + body + "</p>");
            count++;
        }
        return count;
    }

    private boolean acquireDedupLock(String eventType, UUID entityId, LocalDate date) {
        String key = String.format("rentflow:daily-alert:%s:%s:%s", eventType, entityId, date);
        try {
            Boolean acquired = stringRedisTemplate.opsForValue().setIfAbsent(key, "1", DEDUP_TTL);
            return Boolean.TRUE.equals(acquired);
        } catch (Exception ex) {
            log.warn("Redis dedup lock unavailable for {}: {}", key, ex.getMessage());
            return true;
        }
    }

    private void saveNotification(
            UUID userId,
            NotificationType type,
            String title,
            String content,
            String refType,
            UUID refId
    ) {
        notificationRepository.save(InAppNotification.builder()
                .userId(userId)
                .type(type)
                .title(title)
                .content(content)
                .referenceType(refType)
                .referenceId(refId)
                .build());
    }

    private void sendEmailToUser(UUID userId, String subject, String html) {
        userRepository.findById(userId)
                .map(User::getEmail)
                .filter(email -> email != null && !email.isBlank())
                .ifPresent(email -> emailNotificationPort.sendEmail(email, subject, html, List.of()));
    }
}
