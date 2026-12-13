package com.rentflow.module.payment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import com.rentflow.module.notification.repository.InAppNotificationRepository;
import com.rentflow.module.payment.domain.PaymentMethod;
import com.rentflow.module.payment.domain.PaymentTransaction;
import com.rentflow.module.payment.dto.SepayWebhookPayload;
import com.rentflow.module.payment.dto.SepayWebhookResult;
import com.rentflow.module.payment.repository.PaymentTransactionRepository;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

@ExtendWith(MockitoExtension.class)
class SepayWebhookServiceTest {

    @Mock
    private InvoiceRepository invoiceRepository;
    @Mock
    private BuildingRepository buildingRepository;
    @Mock
    private PaymentTransactionRepository paymentTransactionRepository;
    @Mock
    private InAppNotificationRepository notificationRepository;
    @Mock
    private InvoiceCalculationService invoiceCalculationService;
    @Mock
    private StringRedisTemplate stringRedisTemplate;
    @Mock
    private ValueOperations<String, String> valueOps;
    @Mock
    private TransactionTemplate transactionTemplate;
    @Mock
    private RentFlowMetrics rentFlowMetrics;

    private SepayProperties sepayProperties;
    private SepayWebhookService service;

    private UUID buildingId;
    private UUID ownerId;
    private UUID tenantId;
    private Invoice invoice;

    @BeforeEach
    void setUp() {
        sepayProperties = new SepayProperties();
        sepayProperties.setEnabled(true);
        sepayProperties.setApiKey("test-secret-key");

        service = new SepayWebhookService(
                sepayProperties,
                invoiceRepository,
                buildingRepository,
                paymentTransactionRepository,
                notificationRepository,
                invoiceCalculationService,
                stringRedisTemplate,
                transactionTemplate,
                rentFlowMetrics
        );

        buildingId = UUID.randomUUID();
        ownerId = UUID.randomUUID();
        tenantId = UUID.randomUUID();

        invoice = Invoice.builder()
                .invoiceCode("INV-202612-1001")
                .buildingId(buildingId)
                .roomId(UUID.randomUUID())
                .contractId(UUID.randomUUID())
                .tenantUserId(tenantId)
                .billingMonth("2026-12")
                .totalAmount(new BigDecimal("3500000.00"))
                .paidAmount(BigDecimal.ZERO.setScale(2))
                .status(InvoiceStatus.ISSUED)
                .build();
        invoice.setId(UUID.randomUUID());

        lenient().when(stringRedisTemplate.opsForValue()).thenReturn(valueOps);
        lenient().when(valueOps.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        lenient().when(transactionTemplate.execute(any())).thenAnswer(inv -> {
            TransactionCallback<?> cb = inv.getArgument(0);
            return cb.doInTransaction(null);
        });
    }

    @Test
    @DisplayName("Valid SePay webhook marks invoice PAID, records VIETQR payment, and notifies")
    void validWebhookReconcilesFullPayment() {
        when(paymentTransactionRepository.existsByTransactionRef("SEPAY-99001")).thenReturn(false);
        when(invoiceRepository.findByInvoiceCodeIgnoreCase("INV-202612-1001")).thenReturn(Optional.of(invoice));
        when(buildingRepository.findById(buildingId)).thenReturn(Optional.of(Building.builder().ownerId(ownerId).build()));

        SepayWebhookPayload payload = new SepayWebhookPayload(
                99001L, "MB", "2026-12-13 16:30:00", "0901000001", null,
                "BT-01 P.101 2026-12 INV-202612-1001", "in", new BigDecimal("3500000"),
                null, null, "FT99001", ""
        );

        SepayWebhookResult result = service.processWebhook("Apikey test-secret-key", payload);

        assertThat(result.success()).isTrue();
        assertThat(result.status()).isEqualTo("PROCESSED");
        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.PAID);
        assertThat(invoice.getPaidAmount()).isEqualByComparingTo("3500000.00");
        verify(paymentTransactionRepository).save(any(PaymentTransaction.class));
        verify(rentFlowMetrics).recordPaymentRecorded(PaymentMethod.VIETQR);
    }

    @Test
    @DisplayName("Partial SePay transfer marks invoice PARTIALLY_PAID")
    void partialTransferMarksPartiallyPaid() {
        when(paymentTransactionRepository.existsByTransactionRef("SEPAY-99002")).thenReturn(false);
        when(invoiceRepository.findByInvoiceCodeIgnoreCase("INV-202612-1001")).thenReturn(Optional.of(invoice));
        when(buildingRepository.findById(buildingId)).thenReturn(Optional.of(Building.builder().ownerId(ownerId).build()));

        SepayWebhookPayload payload = new SepayWebhookPayload(
                99002L, "VCB", "2026-12-13 16:31:00", "1029384756", null,
                "Thanh toan INV-202612-1001 dot 1", "in", new BigDecimal("2000000"),
                null, null, "FT99002", ""
        );

        SepayWebhookResult result = service.processWebhook("Apikey test-secret-key", payload);

        assertThat(result.status()).isEqualTo("PROCESSED");
        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.PARTIALLY_PAID);
        assertThat(invoice.getPaidAmount()).isEqualByComparingTo("2000000.00");
    }

    @Test
    @DisplayName("Duplicate SePay webhook id is idempotently skipped without double-crediting")
    void duplicateWebhookSkipped() {
        when(paymentTransactionRepository.existsByTransactionRef("SEPAY-99001")).thenReturn(true);

        SepayWebhookPayload payload = new SepayWebhookPayload(
                99001L, "MB", "2026-12-13 16:30:00", "0901000001", null,
                "INV-202612-1001", "in", new BigDecimal("3500000"), null, null, "FT99001", ""
        );

        SepayWebhookResult result = service.processWebhook("Apikey test-secret-key", payload);

        assertThat(result.status()).isEqualTo("DUPLICATE");
        verify(paymentTransactionRepository, never()).save(any());
        verify(invoiceRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Invalid SePay API key throws UNAUTHORIZED")
    void invalidApiKeyThrowsUnauthorized() {
        SepayWebhookPayload payload = new SepayWebhookPayload(
                99003L, "MB", "2026-12-13", "0901000001", null,
                "INV-202612-1001", "in", new BigDecimal("3500000"), null, null, "FT99003", ""
        );

        assertThatThrownBy(() -> service.processWebhook("Apikey wrong-key", payload))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ErrorCode.UNAUTHORIZED);
    }

    @Test
    @DisplayName("Outgoing transfer (transferType=out) is ignored")
    void outgoingTransferIgnored() {
        SepayWebhookPayload payload = new SepayWebhookPayload(
                99004L, "MB", "2026-12-13", "0901000001", null,
                "INV-202612-1001", "out", new BigDecimal("3500000"), null, null, "FT99004", ""
        );

        SepayWebhookResult result = service.processWebhook("Apikey test-secret-key", payload);

        assertThat(result.status()).isEqualTo("IGNORED");
        verify(invoiceRepository, never()).findByInvoiceCodeIgnoreCase(anyString());
    }
}
