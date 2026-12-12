package com.rentflow.module.billing.strategy;

import com.rentflow.module.building.domain.PricingModel;
import com.rentflow.module.building.domain.ServiceConfig;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class MeterFeeCalculator implements ServiceFeeCalculator {

    @Override
    public PricingModel supportedModel() {
        return PricingModel.METER;
    }

    @Override
    public FeeCalculationResult calculate(FeeCalculationContext context) {
        ServiceConfig config = context.serviceConfig();
        BigDecimal usage = context.usageAmount() != null
                ? context.usageAmount().max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal unitPrice = config.getUnitPrice().setScale(2, RoundingMode.HALF_UP);
        BigDecimal amount = usage.multiply(unitPrice).setScale(2, RoundingMode.HALF_UP);

        return new FeeCalculationResult(
                usage,
                config.getUnitLabel(),
                unitPrice,
                amount,
                Map.of("pricingModel", PricingModel.METER.name())
        );
    }
}
