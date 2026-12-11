package com.rentflow.module.building.dto;

import com.rentflow.module.building.domain.PricingModel;
import com.rentflow.module.building.domain.ServiceType;
import com.rentflow.module.building.domain.TierRule;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

public record ServiceConfigRequest(
        @NotNull(message = "Loại dịch vụ không được để trống")
        ServiceType serviceType,

        @NotBlank(message = "Tên dịch vụ không được để trống")
        @Size(max = 150, message = "Tên dịch vụ tối đa 150 ký tự")
        String name,

        @NotNull(message = "Phương thức tính phí không được để trống")
        PricingModel pricingModel,

        @NotNull(message = "Đơn giá không được để trống")
        @DecimalMin(value = "0", message = "Đơn giá không được âm")
        BigDecimal unitPrice,

        @NotBlank(message = "Đơn vị tính không được để trống")
        @Size(max = 30, message = "Đơn vị tính tối đa 30 ký tự")
        String unitLabel,

        List<TierRule> tierRules,

        Boolean isMandatory,

        Boolean isActive
) {}
