package com.rentflow.module.building.controller;

import com.rentflow.common.dto.ApiResponse;
import com.rentflow.module.building.dto.ServiceConfigRequest;
import com.rentflow.module.building.dto.ServiceConfigResponse;
import com.rentflow.module.building.service.ServiceConfigService;
import com.rentflow.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/manage/buildings/{buildingId}/services")
@RequiredArgsConstructor
@Tag(name = "Service Configs", description = "Cấu hình bảng giá dịch vụ theo khu trọ (bậc thang, đồng hồ, đầu người, cố định)")
public class ServiceConfigController {

    private final ServiceConfigService serviceConfigService;

    @GetMapping
    @Operation(summary = "Danh sách bảng giá dịch vụ của khu trọ")
    public ResponseEntity<ApiResponse<List<ServiceConfigResponse>>> listServices(
            @PathVariable UUID buildingId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(serviceConfigService.listServices(buildingId, principal)));
    }

    @PostMapping
    @Operation(summary = "Thêm cấu hình dịch vụ mới cho khu trọ")
    public ResponseEntity<ApiResponse<ServiceConfigResponse>> createService(
            @PathVariable UUID buildingId,
            @Valid @RequestBody ServiceConfigRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        ServiceConfigResponse created = serviceConfigService.createService(buildingId, request, principal);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Thêm cấu hình dịch vụ thành công"));
    }

    @PutMapping("/{serviceId}")
    @Operation(summary = "Cập nhật cấu hình dịch vụ")
    public ResponseEntity<ApiResponse<ServiceConfigResponse>> updateService(
            @PathVariable UUID buildingId,
            @PathVariable UUID serviceId,
            @Valid @RequestBody ServiceConfigRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        ServiceConfigResponse updated = serviceConfigService.updateService(buildingId, serviceId, request, principal);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Cập nhật cấu hình dịch vụ thành công"));
    }

    @DeleteMapping("/{serviceId}")
    @Operation(summary = "Xóa cấu hình dịch vụ")
    public ResponseEntity<ApiResponse<Void>> deleteService(
            @PathVariable UUID buildingId,
            @PathVariable UUID serviceId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        serviceConfigService.deleteService(buildingId, serviceId, principal);
        return ResponseEntity.ok(ApiResponse.okMessage("Xóa cấu hình dịch vụ thành công"));
    }
}
