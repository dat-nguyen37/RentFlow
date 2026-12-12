package com.rentflow.module.billing.strategy;

import com.rentflow.module.building.domain.PricingModel;
import com.rentflow.module.building.domain.ServiceConfig;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class FixedRoomFeeCalculator implements ServiceFeeCalculator {

    @Override
    public PricingModel supportedModel() {
        return PricingModel.FIXED_ROOM;
    }

    @Override
    public FeeCalculationResult calculate(FeeCalculationContext context) {
        ServiceConfig config = context.serviceConfig();
        BigDecimal unitPrice = config.getUnitPrice().setScale(2, RoundingMode.HALF_UP);
        return new FeeCalculationResult(
                BigDecimal.ONE.setScale(2, RoundingMode.HALF_UP),
                config.getUnitLabel(),
                unitPrice,
                unitPrice,
                Map.of("pricingModel", PricingModel.FIXED_ROOM.name())
        );
    }
}
