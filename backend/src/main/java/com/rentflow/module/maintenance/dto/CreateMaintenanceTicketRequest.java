package com.rentflow.module.maintenance.dto;

import com.rentflow.module.maintenance.domain.MaintenanceCategory;
import com.rentflow.module.maintenance.domain.MaintenancePriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CreateMaintenanceTicketRequest(
        UUID contractId,

        @NotBlank(message = "Tiêu đề sự cố không được để trống")
        @Size(max = 255, message = "Tiêu đề tối đa 255 ký tự")
        String title,

        @NotBlank(message = "Mô tả chi tiết sự cố không được để trống")
        String description,

        @NotNull(message = "Danh mục sự cố không được để trống")
        MaintenanceCategory category,

        MaintenancePriority priority
) {}
