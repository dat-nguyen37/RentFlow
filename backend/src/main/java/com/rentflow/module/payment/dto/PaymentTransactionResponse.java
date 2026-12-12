package com.rentflow.module.payment.dto;

import com.rentflow.module.payment.domain.PaymentMethod;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record PaymentTransactionResponse(
        UUID id,
        UUID invoiceId,
        UUID buildingId,
        BigDecimal amount,
        PaymentMethod paymentMethod,
        String transactionRef,
        OffsetDateTime paidAt,
        UUID recordedBy,
        String recordedByName,
        String notes
) {}
