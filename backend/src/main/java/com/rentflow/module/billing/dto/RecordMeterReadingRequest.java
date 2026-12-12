package com.rentflow.module.billing.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;
import java.util.UUID;

public record RecordMeterReadingRequest(
        @NotNull(message = "Phòng trọ không được để trống")
        UUID roomId,

        @NotNull(message = "Dịch vụ công tơ không được để trống")
        UUID serviceConfigId,

        @NotBlank(message = "Kỳ chốt sổ (YYYY-MM) không được để trống")
        @Pattern(regexp = "^[0-9]{4}-(0[1-9]|1[0-2])$", message = "Kỳ chốt sổ phải đúng định dạng YYYY-MM")
        String billingMonth,

        @NotNull(message = "Chỉ số cũ không được để trống")
        @DecimalMin(value = "0", message = "Chỉ số cũ không được âm")
        BigDecimal previousIndex,

        @NotNull(message = "Chỉ số mới không được để trống")
        @DecimalMin(value = "0", message = "Chỉ số mới không được âm")
        BigDecimal currentIndex,

        @NotBlank(message = "Bắt buộc tải lên ảnh chụp công tơ")
        String photoKey,

        String notes
) {}
