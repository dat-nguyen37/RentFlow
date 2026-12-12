package com.rentflow.module.payment.dto;

import com.rentflow.module.payment.domain.PaymentMethod;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record RecordPaymentRequest(
        @NotNull(message = "Số tiền thanh toán không được để trống")
        @DecimalMin(value = "1000", message = "Số tiền thanh toán tối thiểu là 1.000 đ")
        BigDecimal amount,

        @NotNull(message = "Phương thức thanh toán không được để trống")
        PaymentMethod paymentMethod,

        String transactionRef,

        String notes
) {}
