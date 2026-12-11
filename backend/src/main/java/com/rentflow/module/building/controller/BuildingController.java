package com.rentflow.module.building.controller;

import com.rentflow.common.dto.ApiResponse;
import com.rentflow.module.building.dto.BuildingRequest;
import com.rentflow.module.building.dto.BuildingResponse;
import com.rentflow.module.building.service.BuildingService;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/manage/buildings")
@RequiredArgsConstructor
@Tag(name = "Buildings", description = "Quản lý Khu trọ / Tòa nhà và cấu hình tài khoản VietQR")
public class BuildingController {

    private final BuildingService buildingService;

    @GetMapping
    @Operation(summary = "Danh sách khu trọ mà Chủ trọ sở hữu hoặc Quản lý được phân công")
    public ResponseEntity<ApiResponse<List<BuildingResponse>>> listBuildings(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(buildingService.listBuildings(principal)));
    }

    @GetMapping("/{buildingId}")
    @Operation(summary = "Xem chi tiết một khu trọ")
    public ResponseEntity<ApiResponse<BuildingResponse>> getBuilding(
            @PathVariable UUID buildingId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(buildingService.getBuilding(buildingId, principal)));
    }

    @PostMapping
    @PreAuthorize("hasRole('OWNER')")
    @Operation(summary = "Tạo khu trọ mới (chỉ dành cho Chủ trọ)")
    public ResponseEntity<ApiResponse<BuildingResponse>> createBuilding(
            @Valid @RequestBody BuildingRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        BuildingResponse created = buildingService.createBuilding(request, principal);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Tạo khu trọ mới thành công"));
    }

    @PutMapping("/{buildingId}")
    @PreAuthorize("hasRole('OWNER')")
    @Operation(summary = "Cập nhật thông tin khu trọ và tài khoản ngân hàng VietQR")
    public ResponseEntity<ApiResponse<BuildingResponse>> updateBuilding(
            @PathVariable UUID buildingId,
            @Valid @RequestBody BuildingRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        BuildingResponse updated = buildingService.updateBuilding(buildingId, request, principal);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Cập nhật thông tin khu trọ thành công"));
    }

    @DeleteMapping("/{buildingId}")
    @PreAuthorize("hasRole('OWNER')")
    @Operation(summary = "Xóa khu trọ (chỉ khi không còn phòng đang cho thuê)")
    public ResponseEntity<ApiResponse<Void>> deleteBuilding(
            @PathVariable UUID buildingId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        buildingService.deleteBuilding(buildingId, principal);
        return ResponseEntity.ok(ApiResponse.okMessage("Xóa khu trọ thành công"));
    }
}
