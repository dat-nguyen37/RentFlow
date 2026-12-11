package com.rentflow.module.building.domain;

import java.math.BigDecimal;

public record TierRule(
        BigDecimal fromUsage,
        BigDecimal toUsage,
        BigDecimal unitPrice
) {}
