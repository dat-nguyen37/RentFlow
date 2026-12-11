package com.rentflow.module.building.repository;

import com.rentflow.module.building.domain.Building;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BuildingRepository extends JpaRepository<Building, UUID> {

    List<Building> findByOwnerIdOrderByCreatedAtDesc(UUID ownerId);

    List<Building> findByIdInOrderByCreatedAtDesc(Collection<UUID> ids);

    boolean existsByOwnerIdAndCodeIgnoreCase(UUID ownerId, String code);

    boolean existsByOwnerIdAndCodeIgnoreCaseAndIdNot(UUID ownerId, String code, UUID excludeId);
}
