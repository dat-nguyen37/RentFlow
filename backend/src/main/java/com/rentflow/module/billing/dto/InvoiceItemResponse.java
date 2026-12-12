package com.rentflow.module.billing.dto;

import com.rentflow.module.billing.domain.InvoiceItemType;
import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

public record InvoiceItemResponse(
        UUID id,
        InvoiceItemType itemType,
        String description,
        BigDecimal quantity,
        String unitLabel,
        BigDecimal unitPriceSnapshot,
        BigDecimal amount,
        UUID meterReadingId,
        Map<String, Object> metadata
) {}
