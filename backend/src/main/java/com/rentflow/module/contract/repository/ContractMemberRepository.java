package com.rentflow.module.contract.repository;

import com.rentflow.module.contract.domain.ContractMember;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ContractMemberRepository extends JpaRepository<ContractMember, UUID> {

    List<ContractMember> findByContractIdOrderByIsPrimaryTenantDescCreatedAtAsc(UUID contractId);

    long countByContractIdAndIsActiveTrue(UUID contractId);

    @Query("""
            SELECT m.contractId AS contractId, COUNT(m) AS activeCount
            FROM ContractMember m
            WHERE m.contractId IN :contractIds AND m.isActive = true
            GROUP BY m.contractId
            """)
    List<ContractActiveMemberCount> countActiveMembersByContractIds(@Param("contractIds") Collection<UUID> contractIds);

    interface ContractActiveMemberCount {
        UUID getContractId();
        long getActiveCount();
    }
}
