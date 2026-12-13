package com.rentflow.module.dashboard.service;

import com.rentflow.infrastructure.cache.RedisCacheService;
import com.rentflow.module.billing.domain.Invoice;
import com.rentflow.module.billing.domain.InvoiceStatus;
import com.rentflow.module.billing.repository.InvoiceRepository;
import com.rentflow.module.building.domain.Building;
import com.rentflow.module.building.domain.Room;
import com.rentflow.module.building.domain.RoomStatus;
import com.rentflow.module.building.repository.RoomRepository;
import com.rentflow.module.building.service.BuildingAccessService;
import com.rentflow.module.contract.domain.Contract;
import com.rentflow.module.contract.domain.ContractStatus;
import com.rentflow.module.contract.repository.ContractRepository;
import com.rentflow.module.dashboard.dto.DashboardSummaryResponse;
import com.rentflow.module.expense.domain.BuildingExpense;
import com.rentflow.module.expense.repository.BuildingExpenseRepository;
import com.rentflow.module.maintenance.domain.MaintenanceStatus;
import com.rentflow.module.maintenance.repository.MaintenanceTicketRepository;
import com.rentflow.module.payment.domain.PaymentTransaction;
import com.rentflow.module.payment.repository.PaymentTransactionRepository;
import com.rentflow.security.UserPrincipal;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final BuildingAccessService buildingAccessService;
    private final RoomRepository roomRepository;
    private final InvoiceRepository invoiceRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final BuildingExpenseRepository expenseRepository;
    private final ContractRepository contractRepository;
    private final MaintenanceTicketRepository maintenanceTicketRepository;
    private final RedisCacheService redisCacheService;

    @Transactional(readOnly = true)
    public DashboardSummaryResponse getSummary(UUID buildingId, int months, UserPrincipal principal) {
        int safeMonths = Math.min(Math.max(months, 3), 12);
        String cacheKey = String.format(
                "rentflow:cache:dashboard:%s:%s:%d",
                principal.getId(),
                buildingId != null ? buildingId : "all",
                safeMonths
        );
        return redisCacheService.getOrCompute(
                cacheKey,
                DashboardSummaryResponse.class,
                Duration.ofSeconds(60),
                () -> computeSummaryFromDb(buildingId, safeMonths, principal)
        );
    }

    private DashboardSummaryResponse computeSummaryFromDb(UUID buildingId, int safeMonths, UserPrincipal principal) {
        List<Building> buildings = buildingId != null
                ? List.of(buildingAccessService.requireBuildingAccess(buildingId, principal))
                : buildingAccessService.listAccessibleBuildings(principal);

        if (buildings.isEmpty()) {
            return new DashboardSummaryResponse(
                    0, 0, 0, 0, 0, 0, 0.0,
                    BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                    0, 0, 0, List.of()
            );
        }

        Set<UUID> buildingIds = buildings.stream().map(Building::getId).collect(Collectors.toSet());
        List<Room> rooms = roomRepository.findByBuildingIdIn(buildingIds);

        long totalRooms = rooms.size();
        long occupied = rooms.stream().filter(r -> r.getStatus() == RoomStatus.OCCUPIED).count();
        long available = rooms.stream().filter(r -> r.getStatus() == RoomStatus.AVAILABLE).count();
        long holding = rooms.stream().filter(r -> r.getStatus() == RoomStatus.HOLDING).count();
        long maintenance = rooms.stream().filter(r -> r.getStatus() == RoomStatus.MAINTENANCE).count();
        double occupancyRate = totalRooms > 0 ? Math.round((occupied * 1000.0) / totalRooms) / 10.0 : 0.0;

        // Unpaid debt & overdue count
        List<Invoice> invoices = invoiceRepository.findByBuildingIdInOrderByBillingMonthDescCreatedAtDesc(buildingIds);
        BigDecimal totalUnpaidDebt = invoices.stream()
                .filter(i -> i.getStatus() == InvoiceStatus.ISSUED
                        || i.getStatus() == InvoiceStatus.PARTIALLY_PAID
                        || i.getStatus() == InvoiceStatus.OVERDUE)
                .map(i -> i.getTotalAmount().subtract(i.getPaidAmount()).max(BigDecimal.ZERO))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        long overdueCount = invoices.stream()
                .filter(i -> i.getStatus() == InvoiceStatus.OVERDUE
                        || ((i.getStatus() == InvoiceStatus.ISSUED || i.getStatus() == InvoiceStatus.PARTIALLY_PAID)
                                && i.getDueDate().isBefore(LocalDate.now())))
                .count();

        // Open maintenance count
        long openMaintenance = maintenanceTicketRepository.countByBuildingIdInAndStatusIn(
                buildingIds, List.of(MaintenanceStatus.OPEN, MaintenanceStatus.IN_PROGRESS)
        );

        // Expiring contracts within 30 days
        LocalDate today = LocalDate.now();
        LocalDate in30Days = today.plusDays(30);
        List<Contract> contracts = contractRepository.findByBuildingIdInOrderByCreatedAtDesc(buildingIds);
        long expiringContracts = contracts.stream()
                .filter(c -> c.getStatus() == ContractStatus.ACTIVE)
                .filter(c -> !c.getEndDate().isBefore(today) && !c.getEndDate().isAfter(in30Days))
                .count();

        // Monthly Revenue - Expenses - Net Profit Trend
        YearMonth currentYm = YearMonth.now();
        YearMonth startYm = currentYm.minusMonths(safeMonths - 1L);
        LocalDate rangeStart = startYm.atDay(1);
        LocalDate rangeEnd = currentYm.atEndOfMonth();

        OffsetDateTime startDt = rangeStart.atStartOfDay().atOffset(ZoneOffset.ofHours(7));
        OffsetDateTime endDt = rangeEnd.plusDays(1).atStartOfDay().atOffset(ZoneOffset.ofHours(7));

        List<PaymentTransaction> rangePayments = paymentTransactionRepository
                .findByBuildingIdInAndPaidAtBetweenOrderByPaidAtDesc(buildingIds, startDt, endDt);
        List<BuildingExpense> rangeExpenses = expenseRepository
                .findByBuildingIdInAndExpenseDateBetweenOrderByExpenseDateDesc(buildingIds, rangeStart, rangeEnd);

        List<DashboardSummaryResponse.MonthlyProfitPoint> trend = new ArrayList<>();
        for (int i = 0; i < safeMonths; i++) {
            YearMonth ym = startYm.plusMonths(i);
            BigDecimal rev = rangePayments.stream()
                    .filter(p -> YearMonth.from(p.getPaidAt().withOffsetSameInstant(ZoneOffset.ofHours(7))).equals(ym))
                    .map(PaymentTransaction::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .setScale(2, RoundingMode.HALF_UP);

            BigDecimal exp = rangeExpenses.stream()
                    .filter(e -> YearMonth.from(e.getExpenseDate()).equals(ym))
                    .map(BuildingExpense::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .setScale(2, RoundingMode.HALF_UP);

            trend.add(new DashboardSummaryResponse.MonthlyProfitPoint(
                    ym.toString(),
                    rev,
                    exp,
                    rev.subtract(exp).setScale(2, RoundingMode.HALF_UP)
            ));
        }

        DashboardSummaryResponse.MonthlyProfitPoint currentPoint = trend.get(trend.size() - 1);

        return new DashboardSummaryResponse(
                buildings.size(),
                totalRooms,
                occupied,
                available,
                holding,
                maintenance,
                occupancyRate,
                currentPoint.revenue(),
                currentPoint.expenses(),
                currentPoint.netProfit(),
                totalUnpaidDebt,
                overdueCount,
                openMaintenance,
                expiringContracts,
                trend
        );
    }
}
