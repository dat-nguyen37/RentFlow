package com.rentflow.module.billing.strategy;

import com.rentflow.module.building.domain.PricingModel;
import com.rentflow.module.building.domain.ServiceConfig;
import com.rentflow.module.building.domain.TierRule;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class TieredFeeCalculator implements ServiceFeeCalculator {

    @Override
    public PricingModel supportedModel() {
        return PricingModel.TIERED;
    }

    @Override
    public FeeCalculationResult calculate(FeeCalculationContext context) {
        ServiceConfig config = context.serviceConfig();
        BigDecimal totalUsage = context.usageAmount() != null
                ? context.usageAmount().max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        List<TierRule> rules = config.getTierRules() == null
                ? List.of()
                : config.getTierRules().stream()
                        .sorted(Comparator.comparing(TierRule::fromUsage))
                        .toList();

        BigDecimal totalAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        List<Map<String, Object>> breakdown = new ArrayList<>();

        for (TierRule rule : rules) {
            if (totalUsage.compareTo(rule.fromUsage()) <= 0) {
                break;
            }
            BigDecimal upper = rule.toUsage() != null ? totalUsage.min(rule.toUsage()) : totalUsage;
            BigDecimal tierUsage = upper.subtract(rule.fromUsage()).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
            if (tierUsage.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            BigDecimal tierCost = tierUsage.multiply(rule.unitPrice()).setScale(2, RoundingMode.HALF_UP);
            totalAmount = totalAmount.add(tierCost);

            Map<String, Object> entry = new HashMap<>();
            entry.put("from", rule.fromUsage());
            entry.put("to", rule.toUsage());
            entry.put("usage", tierUsage);
            entry.put("unitPrice", rule.unitPrice());
            entry.put("amount", tierCost);
            breakdown.add(entry);
        }

        BigDecimal effectiveUnitPrice = totalUsage.compareTo(BigDecimal.ZERO) > 0
                ? totalAmount.divide(totalUsage, 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        Map<String, Object> metadata = new HashMap<>();
        metadata.put("pricingModel", PricingModel.TIERED.name());
        metadata.put("tiers", breakdown);

        return new FeeCalculationResult(
                totalUsage,
                config.getUnitLabel(),
                effectiveUnitPrice,
                totalAmount.setScale(2, RoundingMode.HALF_UP),
                metadata
        );
    }
}
