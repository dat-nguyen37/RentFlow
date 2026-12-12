package com.rentflow.module.billing.strategy;

import com.rentflow.module.building.domain.ServiceConfig;
import java.math.BigDecimal;

public record FeeCalculationContext(
        ServiceConfig serviceConfig,
        BigDecimal usageAmount,
        int activeOccupants,
        BigDecimal monthlyRent,
        int billedDays,
        int daysInMonth
) {}
