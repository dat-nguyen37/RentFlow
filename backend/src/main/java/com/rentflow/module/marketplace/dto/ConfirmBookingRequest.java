package com.rentflow.module.marketplace.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ConfirmBookingRequest(
        @DecimalMin(value = "0", message = "Số tiền cọc đã nhận không được âm")
        BigDecimal holdDepositPaid,

        @Size(max = 500, message = "Ghi chú xác nhận tối đa 500 ký tự")
        String note
) {}
