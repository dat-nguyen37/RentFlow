package com.rentflow.module.expense.dto;

import com.rentflow.module.expense.domain.ExpenseCategory;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record ExpenseRequest(
        @NotNull(message = "Khu trọ không được để trống")
        UUID buildingId,

        UUID roomId,

        @NotNull(message = "Danh mục chi phí không được để trống")
        ExpenseCategory category,

        @NotBlank(message = "Tiêu đề khoản chi không được để trống")
        @Size(max = 255, message = "Tiêu đề tối đa 255 ký tự")
        String title,

        @NotNull(message = "Số tiền chi không được để trống")
        @DecimalMin(value = "1", message = "Số tiền chi phải lớn hơn 0")
        BigDecimal amount,

        @NotNull(message = "Ngày chi không được để trống")
        LocalDate expenseDate,

        String notes
) {}
