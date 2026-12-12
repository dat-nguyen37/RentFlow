package com.rentflow.module.billing.strategy;

import com.rentflow.module.building.domain.PricingModel;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class ProratedRentFeeCalculator implements ServiceFeeCalculator {

    @Override
    public PricingModel supportedModel() {
        return PricingModel.PRORATED_RENT;
    }

    @Override
    public FeeCalculationResult calculate(FeeCalculationContext context) {
        int daysInMonth = Math.max(context.daysInMonth(), 1);
        int billedDays = Math.min(Math.max(context.billedDays(), 0), daysInMonth);
        BigDecimal monthlyRent = context.monthlyRent() != null
                ? context.monthlyRent().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        BigDecimal dailyRate = monthlyRent.divide(BigDecimal.valueOf(daysInMonth), 0, RoundingMode.HALF_UP)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal amount = billedDays == daysInMonth
                ? monthlyRent
                : monthlyRent
                        .multiply(BigDecimal.valueOf(billedDays))
                        .divide(BigDecimal.valueOf(daysInMonth), 0, RoundingMode.HALF_UP)
                        .setScale(2, RoundingMode.HALF_UP);

        return new FeeCalculationResult(
                BigDecimal.valueOf(billedDays).setScale(2, RoundingMode.HALF_UP),
                "ngày",
                dailyRate,
                amount,
                Map.of(
                        "pricingModel", PricingModel.PRORATED_RENT.name(),
                        "billedDays", billedDays,
                        "daysInMonth", daysInMonth,
                        "monthlyRent", monthlyRent
                )
        );
    }
}
