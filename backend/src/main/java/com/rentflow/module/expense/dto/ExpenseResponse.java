package com.rentflow.module.expense.dto;

import com.rentflow.module.expense.domain.ExpenseCategory;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record ExpenseResponse(
        UUID id,
        UUID buildingId,
        String buildingName,
        UUID roomId,
        String roomNumber,
        ExpenseCategory category,
        String title,
        BigDecimal amount,
        LocalDate expenseDate,
        UUID recordedBy,
        String recordedByName,
        String notes,
        OffsetDateTime createdAt
) {}
