package com.rentflow.module.building.repository;

import com.rentflow.module.building.domain.ServiceConfig;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceConfigRepository extends JpaRepository<ServiceConfig, UUID> {

    List<ServiceConfig> findByBuildingIdOrderByServiceTypeAscCreatedAtAsc(UUID buildingId);
}
