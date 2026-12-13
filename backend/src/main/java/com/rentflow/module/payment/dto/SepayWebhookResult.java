package com.rentflow.module.payment.dto;

import java.math.BigDecimal;

public record SepayWebhookResult(
        boolean success,
        String status,
        String invoiceCode,
        BigDecimal amountRecorded,
        String message
) {}
