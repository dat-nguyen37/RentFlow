package com.rentflow.module.maintenance.dto;

import com.rentflow.module.maintenance.domain.MaintenanceCategory;
import com.rentflow.module.maintenance.domain.MaintenancePriority;
import com.rentflow.module.maintenance.domain.MaintenanceStatus;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record MaintenanceTicketResponse(
        UUID id,
        UUID buildingId,
        String buildingName,
        UUID roomId,
        String roomNumber,
        UUID contractId,
        UUID reportedBy,
        String reportedByName,
        String reportedByPhone,
        String title,
        String description,
        MaintenanceCategory category,
        MaintenancePriority priority,
        MaintenanceStatus status,
        List<String> photos,
        String resolutionNotes,
        OffsetDateTime resolvedAt,
        BigDecimal estimatedCost,
        BigDecimal actualCost,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {}
