package com.rentflow.module.building.dto;

import com.rentflow.module.building.domain.AssetCondition;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record RoomAssetRequest(
        @NotBlank(message = "Tên tài sản không được để trống")
        @Size(max = 150, message = "Tên tài sản tối đa 150 ký tự")
        String name,

        @NotBlank(message = "Danh mục tài sản không được để trống")
        @Size(max = 50, message = "Danh mục tối đa 50 ký tự")
        String category,

        @NotNull(message = "Số lượng không được để trống")
        @Min(value = 1, message = "Số lượng tối thiểu là 1")
        Integer quantity,

        @NotNull(message = "Tình trạng tài sản không được để trống")
        AssetCondition condition,

        @NotNull(message = "Giá trị mua không được để trống")
        @DecimalMin(value = "0", message = "Giá trị mua không được âm")
        BigDecimal purchaseValue,

        @NotNull(message = "Giá trị đền bù không được để trống")
        @DecimalMin(value = "0", message = "Giá trị đền bù không được âm")
        BigDecimal compensationValue,

        String notes
) {}
