package com.rentflow.module.maintenance.controller;

import com.rentflow.common.dto.ApiResponse;
import com.rentflow.module.maintenance.dto.CreateMaintenanceTicketRequest;
import com.rentflow.module.maintenance.dto.MaintenanceTicketResponse;
import com.rentflow.module.maintenance.service.MaintenanceService;
import com.rentflow.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tenant/maintenance")
@RequiredArgsConstructor
@Tag(name = "Tenant Maintenance", description = "Khách thuê gửi và theo dõi yêu cầu sửa chữa")
public class TenantMaintenanceController {

    private final MaintenanceService maintenanceService;

    @GetMapping
    @Operation(summary = "Danh sách yêu cầu sửa chữa của Khách thuê")
    public ResponseEntity<ApiResponse<List<MaintenanceTicketResponse>>> listMyTickets(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(maintenanceService.listTenantTickets(principal)));
    }

    @PostMapping
    @Operation(summary = "Gửi yêu cầu sửa chữa / báo sự cố mới")
    public ResponseEntity<ApiResponse<MaintenanceTicketResponse>> createTicket(
            @Valid @RequestBody CreateMaintenanceTicketRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        MaintenanceTicketResponse created = maintenanceService.createTenantTicket(request, principal);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Đã gửi yêu cầu sửa chữa tới Chủ trọ"));
    }
}
