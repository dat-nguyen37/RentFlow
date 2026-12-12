package com.rentflow.module.dashboard.dto;

import java.math.BigDecimal;
import java.util.List;

public record DashboardSummaryResponse(
        int totalBuildings,
        long totalRooms,
        long occupiedRooms,
        long availableRooms,
        long holdingRooms,
        long maintenanceRooms,
        double occupancyRate,
        BigDecimal currentMonthRevenue,
        BigDecimal currentMonthExpenses,
        BigDecimal currentMonthNetProfit,
        BigDecimal totalUnpaidDebt,
        long overdueInvoiceCount,
        long openMaintenanceCount,
        long expiringContractsCount,
        List<MonthlyProfitPoint> monthlyTrend
) {
    public record MonthlyProfitPoint(
            String month,
            BigDecimal revenue,
            BigDecimal expenses,
            BigDecimal netProfit
    ) {}
}
