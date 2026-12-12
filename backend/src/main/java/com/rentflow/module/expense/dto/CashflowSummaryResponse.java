package com.rentflow.module.expense.dto;

import java.math.BigDecimal;

public record CashflowSummaryResponse(
        String month,
        BigDecimal totalCollected,
        BigDecimal totalExpenses,
        BigDecimal netProfit,
        long expenseCount
) {}
