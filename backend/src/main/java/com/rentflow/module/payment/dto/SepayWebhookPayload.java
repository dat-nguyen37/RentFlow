package com.rentflow.module.payment.dto;

import java.math.BigDecimal;

/**
 * Official SePay Webhook JSON payload (https://docs.sepay.vn/tich-hop-webhooks.html).
 */
public record SepayWebhookPayload(
        Long id,
        String gateway,
        String transactionDate,
        String accountNumber,
        String code,
        String content,
        String transferType,
        BigDecimal transferAmount,
        BigDecimal accumulated,
        String subAccount,
        String referenceCode,
        String description
) {}
