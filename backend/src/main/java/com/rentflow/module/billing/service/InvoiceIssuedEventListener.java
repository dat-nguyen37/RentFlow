package com.rentflow.module.billing.service;

import com.rentflow.common.port.DocumentStoragePort;
import com.rentflow.common.port.EmailNotificationPort;
import com.rentflow.common.port.PdfRenderPort;
import com.rentflow.config.MinioProperties;
import com.rentflow.module.auth.domain.User;
import com.rentflow.module.auth.repository.UserRepository;
import com.rentflow.module.billing.domain.Invoice;
import com.rentflow.module.billing.domain.InvoiceItem;
import com.rentflow.module.billing.event.InvoiceIssuedEvent;
import com.rentflow.module.billing.repository.InvoiceItemRepository;
import com.rentflow.module.billing.repository.InvoiceRepository;
import com.rentflow.module.building.domain.Building;
import com.rentflow.module.building.domain.Room;
import com.rentflow.module.building.repository.BuildingRepository;
import com.rentflow.module.building.repository.RoomRepository;
import com.rentflow.module.notification.domain.InAppNotification;
import com.rentflow.module.notification.domain.NotificationType;
import com.rentflow.module.notification.repository.InAppNotificationRepository;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.URLConnection;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class InvoiceIssuedEventListener {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final InvoiceRepository invoiceRepository;
    private final InvoiceItemRepository invoiceItemRepository;
    private final BuildingRepository buildingRepository;
    private final RoomRepository roomRepository;
    private final UserRepository userRepository;
    private final InAppNotificationRepository notificationRepository;
    private final InvoiceCalculationService invoiceCalculationService;
    private final PdfRenderPort pdfRenderPort;
    private final DocumentStoragePort documentStoragePort;
    private final EmailNotificationPort emailNotificationPort;
    private final MinioProperties minioProperties;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onInvoiceIssued(InvoiceIssuedEvent event) {
        try {
            Invoice invoice = invoiceRepository.findById(event.invoiceId()).orElse(null);
            if (invoice == null) {
                return;
            }
            Building building = buildingRepository.findById(invoice.getBuildingId()).orElse(null);
            Room room = roomRepository.findById(invoice.getRoomId()).orElse(null);
            User tenant = userRepository.findById(invoice.getTenantUserId()).orElse(null);
            List<InvoiceItem> items = invoiceItemRepository.findByInvoiceIdOrderByCreatedAtAsc(invoice.getId());

            String transferNote = invoiceCalculationService.buildTransferContent(invoice, building, room);
            BigDecimal remaining = invoice.getTotalAmount().subtract(invoice.getPaidAmount())
                    .max(BigDecimal.ZERO)
                    .setScale(2, RoundingMode.HALF_UP);

            byte[] qrBytes = fetchVietQrImageQuietly(invoice.getVietqrContent());

            List<Map<String, Object>> itemRows = items.stream()
                    .map(it -> {
                        Map<String, Object> m = new HashMap<>();
                        m.put("description", it.getDescription());
                        m.put("quantity", it.getQuantity().stripTrailingZeros().toPlainString());
                        m.put("unitLabel", it.getUnitLabel() != null ? it.getUnitLabel() : "");
                        m.put("unitPriceSnapshot", it.getUnitPriceSnapshot());
                        m.put("amount", it.getAmount());
                        return m;
                    })
                    .toList();

            Map<String, Object> vars = new HashMap<>();
            vars.put("invoiceCode", invoice.getInvoiceCode());
            vars.put("billingMonth", invoice.getBillingMonth());
            vars.put("issueDate", invoice.getIssueDate().format(DATE_FMT));
            vars.put("dueDate", invoice.getDueDate().format(DATE_FMT));
            vars.put("buildingName", building != null ? building.getName() : "-");
            vars.put("roomNumber", room != null ? room.getRoomNumber() : "-");
            vars.put("tenantName", tenant != null ? tenant.getFullName() : "-");
            vars.put("tenantPhone", tenant != null ? tenant.getPhone() : "-");
            vars.put("items", itemRows);
            vars.put("subtotalAmount", invoice.getSubtotalAmount());
            vars.put("adjustmentAmount", invoice.getAdjustmentAmount());
            vars.put("totalAmount", invoice.getTotalAmount());
            vars.put("paidAmount", invoice.getPaidAmount());
            vars.put("remainingAmount", remaining);
            vars.put("bankCode", building != null && building.getBankCode() != null ? building.getBankCode() : "-");
            vars.put("bankAccountNumber", building != null && building.getBankAccountNumber() != null ? building.getBankAccountNumber() : "-");
            vars.put("bankAccountName", building != null && building.getBankAccountName() != null ? building.getBankAccountName() : "-");
            vars.put("transferContent", transferNote);
            vars.put("vietQrImageBytes", qrBytes);

            byte[] pdfBytes = pdfRenderPort.render("invoice", vars);
            String bucket = minioProperties.getBuckets().getDocumentsPdf();
            String pdfKey = String.format("invoices/%s/%s.pdf", invoice.getBillingMonth(), invoice.getInvoiceCode());
            documentStoragePort.uploadBytes(bucket, pdfKey, pdfBytes, "application/pdf");

            invoice.setPdfKey(pdfKey);
            invoiceRepository.save(invoice);

            // Create In-App Notification for Tenant
            notificationRepository.save(InAppNotification.builder()
                    .userId(invoice.getTenantUserId())
                    .type(NotificationType.INVOICE_ISSUED)
                    .title("Hóa đơn tiền phòng tháng " + invoice.getBillingMonth())
                    .content("Phòng " + (room != null ? room.getRoomNumber() : "")
                            + " đã có hóa đơn " + invoice.getInvoiceCode()
                            + " với tổng số tiền " + invoice.getTotalAmount().setScale(0, RoundingMode.HALF_UP) + " đ. Hạn thanh toán: "
                            + invoice.getDueDate().format(DATE_FMT) + ".")
                    .referenceType("INVOICE")
                    .referenceId(invoice.getId())
                    .build());

            // Send Email with PDF Receipt attached
            if (tenant != null && tenant.getEmail() != null) {
                String subject = "[RentFlow] Hóa đơn tiền phòng tháng " + invoice.getBillingMonth()
                        + " - Phòng " + (room != null ? room.getRoomNumber() : "");
                String html = "<p>Xin chào <strong>" + tenant.getFullName() + "</strong>,</p>"
                        + "<p>Hóa đơn kỳ <strong>" + invoice.getBillingMonth() + "</strong> (" + invoice.getInvoiceCode()
                        + ") đã được phát hành với tổng số tiền <strong>"
                        + invoice.getTotalAmount().setScale(0, RoundingMode.HALF_UP) + " đ</strong>.</p>"
                        + "<p>Hạn thanh toán: <strong>" + invoice.getDueDate().format(DATE_FMT) + "</strong>.</p>"
                        + "<p>Vui lòng xem phiếu thu PDF đính kèm hoặc đăng nhập Cổng Khách thuê để quét mã VietQR.</p>"
                        + "<p>Trân trọng,<br/>RentFlow</p>";
                emailNotificationPort.sendEmail(
                        tenant.getEmail(),
                        subject,
                        html,
                        List.of(new EmailNotificationPort.EmailAttachment(
                                invoice.getInvoiceCode() + ".pdf",
                                pdfBytes,
                                "application/pdf"
                        ))
                );
            }

            log.info("Async InvoiceIssuedEvent completed for invoice {}", invoice.getInvoiceCode());
        } catch (Exception ex) {
            log.error("Failed to process InvoiceIssuedEvent for invoiceId={}", event.invoiceId(), ex);
        }
    }

    private byte[] fetchVietQrImageQuietly(String url) {
        if (url == null || url.isBlank()) {
            return null;
        }
        try {
            URLConnection conn = URI.create(url).toURL().openConnection();
            conn.setConnectTimeout(4000);
            conn.setReadTimeout(4000);
            try (InputStream is = conn.getInputStream()) {
                return is.readAllBytes();
            }
        } catch (Exception ex) {
            log.debug("Could not download VietQR image for PDF embedding (offline/timeout): {}", ex.getMessage());
            return null;
        }
    }
}
