package com.rentflow.module.contract.repository;

import com.rentflow.module.contract.domain.Contract;
import com.rentflow.module.contract.domain.ContractStatus;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContractRepository extends JpaRepository<Contract, UUID> {

    List<Contract> findByBuildingIdInOrderByCreatedAtDesc(Collection<UUID> buildingIds);

    List<Contract> findByBuildingIdOrderByCreatedAtDesc(UUID buildingId);

    List<Contract> findByTenantUserIdOrderByCreatedAtDesc(UUID tenantUserId);

    List<Contract> findByStatusAndEndDate(ContractStatus status, LocalDate endDate);

    boolean existsByRoomIdAndStatusIn(UUID roomId, Collection<ContractStatus> statuses);

    boolean existsByContractCode(String contractCode);
}
