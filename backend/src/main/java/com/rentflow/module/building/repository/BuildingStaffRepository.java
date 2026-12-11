package com.rentflow.module.building.repository;

import com.rentflow.module.building.domain.BuildingStaff;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BuildingStaffRepository extends JpaRepository<BuildingStaff, UUID> {

    List<BuildingStaff> findByBuildingIdOrderByCreatedAtDesc(UUID buildingId);

    List<BuildingStaff> findByUserId(UUID userId);

    boolean existsByBuildingIdAndUserId(UUID buildingId, UUID userId);
}
