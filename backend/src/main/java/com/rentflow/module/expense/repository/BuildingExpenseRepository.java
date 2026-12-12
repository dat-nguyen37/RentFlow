package com.rentflow.module.expense.repository;

import com.rentflow.module.expense.domain.BuildingExpense;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BuildingExpenseRepository extends JpaRepository<BuildingExpense, UUID> {

    List<BuildingExpense> findByBuildingIdInOrderByExpenseDateDescCreatedAtDesc(Collection<UUID> buildingIds);

    List<BuildingExpense> findByBuildingIdOrderByExpenseDateDescCreatedAtDesc(UUID buildingId);

    List<BuildingExpense> findByBuildingIdInAndExpenseDateBetweenOrderByExpenseDateDesc(
            Collection<UUID> buildingIds,
            LocalDate startDate,
            LocalDate endDate
    );
}
