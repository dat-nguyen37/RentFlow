package com.rentflow.module.billing.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.UUID;

public record GenerateBatchInvoicesRequest(
        @NotNull(message = "Khu trọ không được để trống")
        UUID buildingId,

        @NotBlank(message = "Kỳ hóa đơn (YYYY-MM) không được để trống")
        @Pattern(regexp = "^[0-9]{4}-(0[1-9]|1[0-2])$", message = "Kỳ hóa đơn phải đúng định dạng YYYY-MM")
        String billingMonth
) {}
