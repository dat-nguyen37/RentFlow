package com.rentflow.module.building.controller;

import com.rentflow.common.dto.ApiResponse;
import com.rentflow.module.building.dto.AssignStaffRequest;
import com.rentflow.module.building.dto.BuildingStaffResponse;
import com.rentflow.module.building.service.BuildingStaffService;
import com.rentflow.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/manage/buildings/{buildingId}/staff")
@RequiredArgsConstructor
@Tag(name = "Building Staff", description = "Phân quyền Quản lý khu trọ (MANAGER)")
public class BuildingStaffController {

    private final BuildingStaffService buildingStaffService;

    @GetMapping
    @Operation(summary = "Danh sách Quản lý được phân công cho khu trọ")
    public ResponseEntity<ApiResponse<List<BuildingStaffResponse>>> listStaff(
            @PathVariable UUID buildingId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(buildingStaffService.listStaff(buildingId, principal)));
    }

    @PostMapping
    @PreAuthorize("hasRole('OWNER')")
    @Operation(summary = "Phân công Quản lý khu (hoặc tạo mới tài khoản MANAGER rồi gán vào khu)")
    public ResponseEntity<ApiResponse<BuildingStaffResponse>> assignManager(
            @PathVariable UUID buildingId,
            @Valid @RequestBody AssignStaffRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        BuildingStaffResponse assigned = buildingStaffService.assignManager(buildingId, request, principal);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(assigned, "Phân công quản lý khu trọ thành công"));
    }

    @DeleteMapping("/{staffId}")
    @PreAuthorize("hasRole('OWNER')")
    @Operation(summary = "Gỡ phân công Quản lý khỏi khu trọ")
    public ResponseEntity<ApiResponse<Void>> removeStaff(
            @PathVariable UUID buildingId,
            @PathVariable UUID staffId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        buildingStaffService.removeStaff(buildingId, staffId, principal);
        return ResponseEntity.ok(ApiResponse.okMessage("Đã gỡ phân công quản lý khỏi khu trọ"));
    }
}
