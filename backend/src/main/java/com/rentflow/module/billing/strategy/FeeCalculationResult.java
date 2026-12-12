package com.rentflow.module.billing.strategy;

import java.math.BigDecimal;
import java.util.Map;

public record FeeCalculationResult(
        BigDecimal quantity,
        String unitLabel,
        BigDecimal unitPriceSnapshot,
        BigDecimal amount,
        Map<String, Object> metadata
) {}
