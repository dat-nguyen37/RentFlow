package com.rentflow.module.maintenance.dto;

import com.rentflow.module.maintenance.domain.MaintenancePriority;
import com.rentflow.module.maintenance.domain.MaintenanceStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record UpdateMaintenanceTicketRequest(
        @NotNull(message = "Trạng thái xử lý không được để trống")
        MaintenanceStatus status,

        MaintenancePriority priority,

        String resolutionNotes,

        @DecimalMin(value = "0", message = "Chi phí dự kiến không được âm")
        BigDecimal estimatedCost,

        @DecimalMin(value = "0", message = "Chi phí thực tế không được âm")
        BigDecimal actualCost
) {}
