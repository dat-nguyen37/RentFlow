package com.rentflow.module.billing.strategy;

import com.rentflow.common.exception.BusinessException;
import com.rentflow.common.exception.ErrorCode;
import com.rentflow.module.building.domain.PricingModel;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class ServiceFeeCalculatorFactory {

    private final Map<PricingModel, ServiceFeeCalculator> calculators = new EnumMap<>(PricingModel.class);

    public ServiceFeeCalculatorFactory(List<ServiceFeeCalculator> calculatorList) {
        for (ServiceFeeCalculator calculator : calculatorList) {
            calculators.put(calculator.supportedModel(), calculator);
        }
    }

    public ServiceFeeCalculator getCalculator(PricingModel pricingModel) {
        ServiceFeeCalculator calculator = calculators.get(pricingModel);
        if (calculator == null) {
            throw new BusinessException(
                    ErrorCode.INVALID_REQUEST,
                    "Không tìm thấy bộ tính phí cho phương thức: " + pricingModel
            );
        }
        return calculator;
    }
}
