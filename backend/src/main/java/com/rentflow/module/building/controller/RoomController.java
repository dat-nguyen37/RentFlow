package com.rentflow.module.building.controller;

import com.rentflow.common.dto.ApiResponse;
import com.rentflow.module.building.domain.RoomStatus;
import com.rentflow.module.building.dto.PresignedPhotoUploadRequest;
import com.rentflow.module.building.dto.PresignedPhotoUploadResponse;
import com.rentflow.module.building.dto.RoomListingRequest;
import com.rentflow.module.building.dto.RoomPhotosUpdateRequest;
import com.rentflow.module.building.dto.RoomRequest;
import com.rentflow.module.building.dto.RoomResponse;
import com.rentflow.module.building.service.RoomPhotoUploadService;
import com.rentflow.module.building.service.RoomService;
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
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/manage")
@RequiredArgsConstructor
@Tag(name = "Rooms", description = "Quản lý Phòng trọ, Sơ đồ phòng, Đăng tin công khai và Ảnh phòng MinIO")
public class RoomController {

    private final RoomService roomService;
    private final RoomPhotoUploadService roomPhotoUploadService;

    @GetMapping("/buildings/{buildingId}/rooms")
    @Operation(summary = "Danh sách phòng trong khu trọ (lọc theo trạng thái, tầng)")
    public ResponseEntity<ApiResponse<List<RoomResponse>>> listRooms(
            @PathVariable UUID buildingId,
            @RequestParam(required = false) RoomStatus status,
            @RequestParam(required = false) Integer floor,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(roomService.listRooms(buildingId, status, floor, principal)));
    }

    @PostMapping("/buildings/{buildingId}/rooms")
    @Operation(summary = "Tạo phòng mới trong khu trọ")
    public ResponseEntity<ApiResponse<RoomResponse>> createRoom(
            @PathVariable UUID buildingId,
            @Valid @RequestBody RoomRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        RoomResponse created = roomService.createRoom(buildingId, request, principal);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Tạo phòng trọ thành công"));
    }

    @GetMapping("/rooms/{roomId}")
    @Operation(summary = "Xem chi tiết một phòng trọ")
    public ResponseEntity<ApiResponse<RoomResponse>> getRoom(
            @PathVariable UUID roomId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(roomService.getRoom(roomId, principal)));
    }

    @PutMapping("/rooms/{roomId}")
    @Operation(summary = "Cập nhật thông tin phòng trọ")
    public ResponseEntity<ApiResponse<RoomResponse>> updateRoom(
            @PathVariable UUID roomId,
            @Valid @RequestBody RoomRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        RoomResponse updated = roomService.updateRoom(roomId, request, principal);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Cập nhật thông tin phòng thành công"));
    }

    @PatchMapping("/rooms/{roomId}/listing")
    @Operation(summary = "Bật/tắt đăng tin công khai phòng lên Marketplace")
    public ResponseEntity<ApiResponse<RoomResponse>> updateListing(
            @PathVariable UUID roomId,
            @Valid @RequestBody RoomListingRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        RoomResponse updated = roomService.updateListing(roomId, request, principal);
        String msg = Boolean.TRUE.equals(updated.isListed())
                ? "Đã bật đăng tin công khai cho phòng"
                : "Đã tắt đăng tin công khai cho phòng";
        return ResponseEntity.ok(ApiResponse.ok(updated, msg));
    }

    @PostMapping("/rooms/{roomId}/photos/presign")
    @Operation(summary = "Cấp Presigned PUT URL để upload ảnh phòng trực tiếp lên MinIO")
    public ResponseEntity<ApiResponse<PresignedPhotoUploadResponse>> createPresignedPhotoUpload(
            @PathVariable UUID roomId,
            @Valid @RequestBody PresignedPhotoUploadRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        PresignedPhotoUploadResponse presigned =
                roomPhotoUploadService.createPresignedUploadUrl(roomId, request, principal);
        return ResponseEntity.ok(ApiResponse.ok(presigned));
    }

    @PutMapping("/rooms/{roomId}/photos")
    @Operation(summary = "Cập nhật danh sách URL ảnh phòng sau khi upload lên MinIO")
    public ResponseEntity<ApiResponse<RoomResponse>> updatePhotos(
            @PathVariable UUID roomId,
            @Valid @RequestBody RoomPhotosUpdateRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        RoomResponse updated = roomService.updatePhotos(roomId, request, principal);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Cập nhật bộ ảnh phòng thành công"));
    }

    @DeleteMapping("/rooms/{roomId}")
    @Operation(summary = "Xóa phòng trọ (chỉ khi phòng không ở trạng thái đang thuê hoặc đang giữ chỗ)")
    public ResponseEntity<ApiResponse<Void>> deleteRoom(
            @PathVariable UUID roomId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        roomService.deleteRoom(roomId, principal);
        return ResponseEntity.ok(ApiResponse.okMessage("Xóa phòng trọ thành công"));
    }
}
