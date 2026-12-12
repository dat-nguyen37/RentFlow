package com.rentflow.module.contract.dto;

import com.rentflow.module.building.domain.AssetCondition;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record TerminateContractRequest(
        @NotBlank(message = "Lý do thanh lý không được để trống")
        String terminationReason,

        @Valid
        List<FinalUtilityItem> utilityItems,

        @Valid
        List<AssetDamageItem> assetDamages
) {
    public record FinalUtilityItem(
            @NotBlank(message = "Tên khoản điện/nước không được để trống")
            String name,

            @NotNull(message = "Chỉ số cũ không được để trống")
            @DecimalMin(value = "0", message = "Chỉ số cũ không được âm")
            BigDecimal previousIndex,

            @NotNull(message = "Chỉ số chốt cuối không được để trống")
            @DecimalMin(value = "0", message = "Chỉ số chốt cuối không được âm")
            BigDecimal finalIndex,

            @NotNull(message = "Đơn giá không được để trống")
            @DecimalMin(value = "0", message = "Đơn giá không được âm")
            BigDecimal unitPrice,

            String unitLabel
    ) {}

    public record AssetDamageItem(
            @NotNull(message = "ID tài sản không được để trống")
            UUID assetId,

            @NotNull(message = "Tình trạng khi trả phòng không được để trống")
            AssetCondition newCondition,

            @NotNull(message = "Số tiền khấu trừ không được để trống")
            @DecimalMin(value = "0", message = "Số tiền khấu trừ không được âm")
            BigDecimal deductionAmount,

            String note
    ) {}
}
