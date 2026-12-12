package com.rentflow.module.expense.service;

import com.rentflow.common.exception.BusinessException;
import com.rentflow.common.exception.ErrorCode;
import com.rentflow.module.auth.domain.User;
import com.rentflow.module.auth.repository.UserRepository;
import com.rentflow.module.building.domain.Building;
import com.rentflow.module.building.domain.Room;
import com.rentflow.module.building.repository.RoomRepository;
import com.rentflow.module.building.service.BuildingAccessService;
import com.rentflow.module.expense.domain.BuildingExpense;
import com.rentflow.module.expense.domain.ExpenseCategory;
import com.rentflow.module.expense.dto.CashflowSummaryResponse;
import com.rentflow.module.expense.dto.ExpenseRequest;
import com.rentflow.module.expense.dto.ExpenseResponse;
import com.rentflow.module.expense.repository.BuildingExpenseRepository;
import com.rentflow.module.payment.domain.PaymentTransaction;
import com.rentflow.module.payment.repository.PaymentTransactionRepository;
import com.rentflow.security.UserPrincipal;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ExpenseService {

    private final BuildingExpenseRepository expenseRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final BuildingAccessService buildingAccessService;
    private final RoomRepository roomRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<ExpenseResponse> listExpenses(
            UUID buildingId,
            String month,
            ExpenseCategory category,
            UserPrincipal principal
    ) {
        List<Building> buildings = buildingId != null
                ? List.of(buildingAccessService.requireBuildingAccess(buildingId, principal))
                : buildingAccessService.listAccessibleBuildings(principal);
        if (buildings.isEmpty()) {
            return List.of();
        }
        Map<UUID, Building> buildingsById = buildings.stream()
                .collect(Collectors.toMap(Building::getId, Function.identity()));

        List<BuildingExpense> expenses;
        if (month != null && !month.isBlank()) {
            YearMonth ym = YearMonth.parse(month);
            expenses = expenseRepository.findByBuildingIdInAndExpenseDateBetweenOrderByExpenseDateDesc(
                    buildingsById.keySet(), ym.atDay(1), ym.atEndOfMonth()
            );
        } else if (buildingId != null) {
            expenses = expenseRepository.findByBuildingIdOrderByExpenseDateDescCreatedAtDesc(buildingId);
        } else {
            expenses = expenseRepository.findByBuildingIdInOrderByExpenseDateDescCreatedAtDesc(buildingsById.keySet());
        }

        List<BuildingExpense> filtered = expenses.stream()
                .filter(e -> category == null || e.getCategory() == category)
                .toList();
        if (filtered.isEmpty()) {
            return List.of();
        }

        Set<UUID> roomIds = filtered.stream().map(BuildingExpense::getRoomId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<UUID, Room> roomsById = roomIds.isEmpty()
                ? Map.of()
                : roomRepository.findAllById(roomIds).stream().collect(Collectors.toMap(Room::getId, Function.identity()));

        Set<UUID> userIds = filtered.stream().map(BuildingExpense::getRecordedBy).collect(Collectors.toSet());
        Map<UUID, User> usersById = userRepository.findAllById(userIds)
                .stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));

        return filtered.stream()
                .map(e -> toResponse(
                        e,
                        buildingsById.get(e.getBuildingId()),
                        e.getRoomId() != null ? roomsById.get(e.getRoomId()) : null,
                        usersById.get(e.getRecordedBy())
                ))
                .toList();
    }

    @Transactional
    public ExpenseResponse createExpense(ExpenseRequest request, UserPrincipal principal) {
        Building building = buildingAccessService.requireBuildingAccess(request.buildingId(), principal);
        Room room = null;
        if (request.roomId() != null) {
            room = roomRepository.findById(request.roomId())
                    .filter(r -> r.getBuildingId().equals(building.getId()))
                    .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy phòng trong khu trọ"));
        }

        BuildingExpense expense = BuildingExpense.builder()
                .buildingId(building.getId())
                .roomId(room != null ? room.getId() : null)
                .category(request.category())
                .title(request.title().trim())
                .amount(request.amount().setScale(2, RoundingMode.HALF_UP))
                .expenseDate(request.expenseDate())
                .recordedBy(principal.getId())
                .notes(trimToNull(request.notes()))
                .build();

        BuildingExpense saved = expenseRepository.save(expense);
        User recorder = userRepository.findById(principal.getId()).orElse(null);
        return toResponse(saved, building, room, recorder);
    }

    @Transactional
    public ExpenseResponse updateExpense(UUID expenseId, ExpenseRequest request, UserPrincipal principal) {
        BuildingExpense expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy khoản chi"));
        Building building = buildingAccessService.requireBuildingAccess(expense.getBuildingId(), principal);
        buildingAccessService.requireBuildingAccess(request.buildingId(), principal);

        Room room = null;
        if (request.roomId() != null) {
            room = roomRepository.findById(request.roomId())
                    .filter(r -> r.getBuildingId().equals(request.buildingId()))
                    .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy phòng trong khu trọ"));
        }

        expense.setBuildingId(request.buildingId());
        expense.setRoomId(room != null ? room.getId() : null);
        expense.setCategory(request.category());
        expense.setTitle(request.title().trim());
        expense.setAmount(request.amount().setScale(2, RoundingMode.HALF_UP));
        expense.setExpenseDate(request.expenseDate());
        expense.setNotes(trimToNull(request.notes()));

        BuildingExpense saved = expenseRepository.save(expense);
        User recorder = userRepository.findById(saved.getRecordedBy()).orElse(null);
        return toResponse(saved, building, room, recorder);
    }

    @Transactional
    public void deleteExpense(UUID expenseId, UserPrincipal principal) {
        BuildingExpense expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy khoản chi"));
        buildingAccessService.requireBuildingAccess(expense.getBuildingId(), principal);
        expenseRepository.delete(expense);
    }

    @Transactional(readOnly = true)
    public CashflowSummaryResponse getMonthlyCashflow(UUID buildingId, String month, UserPrincipal principal) {
        List<Building> buildings = buildingId != null
                ? List.of(buildingAccessService.requireBuildingAccess(buildingId, principal))
                : buildingAccessService.listAccessibleBuildings(principal);

        YearMonth ym = (month != null && !month.isBlank()) ? YearMonth.parse(month) : YearMonth.now();
        if (buildings.isEmpty()) {
            return new CashflowSummaryResponse(ym.toString(), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, 0L);
        }

        Set<UUID> buildingIds = buildings.stream().map(Building::getId).collect(Collectors.toSet());
        LocalDate start = ym.atDay(1);
        LocalDate end = ym.atEndOfMonth();

        List<BuildingExpense> expenses = expenseRepository
                .findByBuildingIdInAndExpenseDateBetweenOrderByExpenseDateDesc(buildingIds, start, end);
        BigDecimal totalExpenses = expenses.stream()
                .map(BuildingExpense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        OffsetDateTime startDt = start.atStartOfDay().atOffset(ZoneOffset.ofHours(7));
        OffsetDateTime endDt = end.plusDays(1).atStartOfDay().atOffset(ZoneOffset.ofHours(7));
        List<PaymentTransaction> payments = paymentTransactionRepository
                .findByBuildingIdInAndPaidAtBetweenOrderByPaidAtDesc(buildingIds, startDt, endDt);
        BigDecimal totalCollected = payments.stream()
                .map(PaymentTransaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal netProfit = totalCollected.subtract(totalExpenses).setScale(2, RoundingMode.HALF_UP);
        return new CashflowSummaryResponse(ym.toString(), totalCollected, totalExpenses, netProfit, expenses.size());
    }

    private ExpenseResponse toResponse(BuildingExpense e, Building b, Room r, User u) {
        return new ExpenseResponse(
                e.getId(),
                e.getBuildingId(),
                b != null ? b.getName() : "—",
                e.getRoomId(),
                r != null ? r.getRoomNumber() : null,
                e.getCategory(),
                e.getTitle(),
                e.getAmount(),
                e.getExpenseDate(),
                e.getRecordedBy(),
                u != null ? u.getFullName() : "—",
                e.getNotes(),
                e.getCreatedAt()
        );
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
