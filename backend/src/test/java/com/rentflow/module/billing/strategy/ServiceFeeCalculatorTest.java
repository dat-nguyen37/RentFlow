package com.rentflow.module.billing.strategy;

import static org.assertj.core.api.Assertions.assertThat;

import com.rentflow.module.building.domain.PricingModel;
import com.rentflow.module.building.domain.ServiceConfig;
import com.rentflow.module.building.domain.ServiceType;
import com.rentflow.module.building.domain.TierRule;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ServiceFeeCalculatorTest {

    private ServiceFeeCalculatorFactory factory;

    @BeforeEach
    void setUp() {
        factory = new ServiceFeeCalculatorFactory(List.of(
                new MeterFeeCalculator(),
                new TieredFeeCalculator(),
                new PerPersonFeeCalculator(),
                new FixedRoomFeeCalculator(),
                new ProratedRentFeeCalculator()
        ));
    }

    @Test
    @DisplayName("METER calculator computes usage * unitPrice with BigDecimal HALF_UP")
    void meterFeeCalculation() {
        ServiceConfig cfg = ServiceConfig.builder()
                .serviceType(ServiceType.ELECTRICITY)
                .name("Điện sinh hoạt")
                .pricingModel(PricingModel.METER)
                .unitPrice(new BigDecimal("3800.00"))
                .unitLabel("kWh")
                .build();

        FeeCalculationResult res = factory.getCalculator(PricingModel.METER)
                .calculate(new FeeCalculationContext(cfg, new BigDecimal("125.5"), 2, BigDecimal.ZERO, 30, 30));

        assertThat(res.amount()).isEqualByComparingTo("476900.00");
        assertThat(res.unitPriceSnapshot()).isEqualByComparingTo("3800.00");
    }

    @Test
    @DisplayName("TIERED calculator computes progressive EVN electricity tiers accurately")
    void tieredFeeCalculation() {
        ServiceConfig cfg = ServiceConfig.builder()
                .serviceType(ServiceType.ELECTRICITY)
                .name("Điện bậc thang")
                .pricingModel(PricingModel.TIERED)
                .unitPrice(BigDecimal.ZERO)
                .unitLabel("kWh")
                .tierRules(List.of(
                        new TierRule(new BigDecimal("0"), new BigDecimal("50"), new BigDecimal("1800")),
                        new TierRule(new BigDecimal("50"), new BigDecimal("100"), new BigDecimal("2000")),
                        new TierRule(new BigDecimal("100"), null, new BigDecimal("2500"))
                ))
                .build();

        // 50*1800 (90,000) + 50*2000 (100,000) + 30*2500 (75,000) = 265,000
        FeeCalculationResult res = factory.getCalculator(PricingModel.TIERED)
                .calculate(new FeeCalculationContext(cfg, new BigDecimal("130"), 2, BigDecimal.ZERO, 30, 30));

        assertThat(res.amount()).isEqualByComparingTo("265000.00");
        assertThat(res.quantity()).isEqualByComparingTo("130.00");
    }

    @Test
    @DisplayName("PER_PERSON calculator multiplies active occupants by unitPrice")
    void perPersonFeeCalculation() {
        ServiceConfig cfg = ServiceConfig.builder()
                .serviceType(ServiceType.WATER)
                .name("Nước khoán")
                .pricingModel(PricingModel.PER_PERSON)
                .unitPrice(new BigDecimal("100000"))
                .unitLabel("người/tháng")
                .build();

        FeeCalculationResult res = factory.getCalculator(PricingModel.PER_PERSON)
                .calculate(new FeeCalculationContext(cfg, BigDecimal.ZERO, 3, BigDecimal.ZERO, 30, 30));

        assertThat(res.amount()).isEqualByComparingTo("300000.00");
    }

    @Test
    @DisplayName("FIXED_ROOM calculator charges fixed room price regardless of occupants")
    void fixedRoomFeeCalculation() {
        ServiceConfig cfg = ServiceConfig.builder()
                .serviceType(ServiceType.INTERNET)
                .name("Wi-Fi phòng")
                .pricingModel(PricingModel.FIXED_ROOM)
                .unitPrice(new BigDecimal("150000"))
                .unitLabel("phòng/tháng")
                .build();

        FeeCalculationResult res = factory.getCalculator(PricingModel.FIXED_ROOM)
                .calculate(new FeeCalculationContext(cfg, BigDecimal.ZERO, 4, BigDecimal.ZERO, 30, 30));

        assertThat(res.amount()).isEqualByComparingTo("150000.00");
    }

    @Test
    @DisplayName("PRORATED_RENT calculator rounds mid-month rent to whole VND")
    void proratedRentCalculation() {
        // 3,100,000 * 15 / 31 = 1,500,000
        FeeCalculationResult res = factory.getCalculator(PricingModel.PRORATED_RENT)
                .calculate(new FeeCalculationContext(null, BigDecimal.ZERO, 1, new BigDecimal("3100000"), 15, 31));

        assertThat(res.amount()).isEqualByComparingTo("1500000.00");
        assertThat(res.quantity()).isEqualByComparingTo("15.00");
    }
}
