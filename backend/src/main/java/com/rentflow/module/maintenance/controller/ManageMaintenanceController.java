package com.rentflow.module.maintenance.controller;

import com.rentflow.common.dto.ApiResponse;
import com.rentflow.module.maintenance.domain.MaintenancePriority;
import com.rentflow.module.maintenance.domain.MaintenanceStatus;
import com.rentflow.module.maintenance.dto.MaintenanceTicketResponse;
import com.rentflow.module.maintenance.dto.UpdateMaintenanceTicketRequest;
import com.rentflow.module.maintenance.service.MaintenanceService;
import com.rentflow.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/manage/maintenance")
@RequiredArgsConstructor
@Tag(name = "Manage Maintenance", description = "Chủ trọ / Quản lý tiếp nhận và cập nhật tiến độ sửa chữa")
public class ManageMaintenanceController {

    private final MaintenanceService maintenanceService;

    @GetMapping
    @Operation(summary = "Danh sách sự cố & bảo trì theo khu trọ")
    public ResponseEntity<ApiResponse<List<MaintenanceTicketResponse>>> listTickets(
            @RequestParam(required = false) UUID buildingId,
            @RequestParam(required = false) MaintenanceStatus status,
            @RequestParam(required = false) MaintenancePriority priority,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                maintenanceService.listManageTickets(buildingId, status, priority, principal)
        ));
    }

    @PatchMapping("/{ticketId}")
    @Operation(summary = "Cập nhật trạng thái, ghi chú xử lý và chi phí sửa chữa")
    public ResponseEntity<ApiResponse<MaintenanceTicketResponse>> updateTicket(
            @PathVariable UUID ticketId,
            @Valid @RequestBody UpdateMaintenanceTicketRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                maintenanceService.updateManageTicket(ticketId, request, principal),
                "Đã cập nhật tiến độ xử lý sự cố"
        ));
    }
}
