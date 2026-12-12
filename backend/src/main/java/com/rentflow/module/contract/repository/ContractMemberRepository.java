package com.rentflow.module.contract.repository;

import com.rentflow.module.contract.domain.ContractMember;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContractMemberRepository extends JpaRepository<ContractMember, UUID> {

    List<ContractMember> findByContractIdOrderByIsPrimaryTenantDescCreatedAtAsc(UUID contractId);

    long countByContractIdAndIsActiveTrue(UUID contractId);
}
