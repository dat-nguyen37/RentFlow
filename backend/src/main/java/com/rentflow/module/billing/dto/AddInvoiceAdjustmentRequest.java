package com.rentflow.module.billing.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record AddInvoiceAdjustmentRequest(
        @NotBlank(message = "Mô tả khoản phát sinh không được để trống")
        String description,

        @NotNull(message = "Số tiền điều chỉnh không được để trống (dương = cộng thêm, âm = giảm trừ)")
        BigDecimal amount
) {}
