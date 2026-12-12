package com.rentflow.module.billing.strategy;

import com.rentflow.module.building.domain.PricingModel;
import com.rentflow.module.building.domain.ServiceConfig;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class PerPersonFeeCalculator implements ServiceFeeCalculator {

    @Override
    public PricingModel supportedModel() {
        return PricingModel.PER_PERSON;
    }

    @Override
    public FeeCalculationResult calculate(FeeCalculationContext context) {
        ServiceConfig config = context.serviceConfig();
        BigDecimal occupants = BigDecimal.valueOf(Math.max(context.activeOccupants(), 1))
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal unitPrice = config.getUnitPrice().setScale(2, RoundingMode.HALF_UP);
        BigDecimal amount = occupants.multiply(unitPrice).setScale(2, RoundingMode.HALF_UP);

        return new FeeCalculationResult(
                occupants,
                config.getUnitLabel(),
                unitPrice,
                amount,
                Map.of("pricingModel", PricingModel.PER_PERSON.name(), "activeOccupants", context.activeOccupants())
        );
    }
}
