package com.rentflow.module.building.controller;

import com.rentflow.common.dto.ApiResponse;
import com.rentflow.module.building.dto.RoomAssetRequest;
import com.rentflow.module.building.dto.RoomAssetResponse;
import com.rentflow.module.building.service.RoomAssetService;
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
@RequestMapping("/api/v1/manage/rooms/{roomId}/assets")
@RequiredArgsConstructor
@Tag(name = "Room Assets", description = "Quản lý danh mục tài sản bàn giao trong phòng")
public class RoomAssetController {

    private final RoomAssetService roomAssetService;

    @GetMapping
    @Operation(summary = "Danh sách tài sản bàn giao của phòng")
    public ResponseEntity<ApiResponse<List<RoomAssetResponse>>> listAssets(
            @PathVariable UUID roomId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(roomAssetService.listAssets(roomId, principal)));
    }

    @PostMapping
    @Operation(summary = "Thêm tài sản bàn giao vào phòng")
    public ResponseEntity<ApiResponse<RoomAssetResponse>> createAsset(
            @PathVariable UUID roomId,
            @Valid @RequestBody RoomAssetRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        RoomAssetResponse created = roomAssetService.createAsset(roomId, request, principal);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Thêm tài sản phòng thành công"));
    }

    @PutMapping("/{assetId}")
    @Operation(summary = "Cập nhật thông tin tài sản phòng")
    public ResponseEntity<ApiResponse<RoomAssetResponse>> updateAsset(
            @PathVariable UUID roomId,
            @PathVariable UUID assetId,
            @Valid @RequestBody RoomAssetRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        RoomAssetResponse updated = roomAssetService.updateAsset(roomId, assetId, request, principal);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Cập nhật tài sản phòng thành công"));
    }

    @DeleteMapping("/{assetId}")
    @Operation(summary = "Xóa tài sản khỏi phòng")
    public ResponseEntity<ApiResponse<Void>> deleteAsset(
            @PathVariable UUID roomId,
            @PathVariable UUID assetId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        roomAssetService.deleteAsset(roomId, assetId, principal);
        return ResponseEntity.ok(ApiResponse.okMessage("Xóa tài sản phòng thành công"));
    }
}
