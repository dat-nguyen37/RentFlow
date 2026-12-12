package com.rentflow.module.billing.strategy;

import com.rentflow.module.building.domain.PricingModel;

public interface ServiceFeeCalculator {

    PricingModel supportedModel();

    FeeCalculationResult calculate(FeeCalculationContext context);
}
