package com.rentflow.module.maintenance.repository;

import com.rentflow.module.maintenance.domain.MaintenanceStatus;
import com.rentflow.module.maintenance.domain.MaintenanceTicket;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MaintenanceTicketRepository extends JpaRepository<MaintenanceTicket, UUID> {

    List<MaintenanceTicket> findByBuildingIdInOrderByCreatedAtDesc(Collection<UUID> buildingIds);

    List<MaintenanceTicket> findByBuildingIdOrderByCreatedAtDesc(UUID buildingId);

    List<MaintenanceTicket> findByReportedByOrderByCreatedAtDesc(UUID reportedBy);

    long countByBuildingIdInAndStatusIn(Collection<UUID> buildingIds, Collection<MaintenanceStatus> statuses);
}
