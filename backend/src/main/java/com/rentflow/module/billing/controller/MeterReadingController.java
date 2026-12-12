package com.rentflow.module.billing.controller;

import com.rentflow.common.dto.ApiResponse;
import com.rentflow.module.billing.dto.MeterReadingResponse;
import com.rentflow.module.billing.dto.RecordMeterReadingRequest;
import com.rentflow.module.billing.service.MeterReadingService;
import com.rentflow.module.building.dto.PresignedPhotoUploadRequest;
import com.rentflow.module.building.dto.PresignedPhotoUploadResponse;
import com.rentflow.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/manage/meter-readings")
@RequiredArgsConstructor
@Tag(name = "Meter Readings", description = "Chốt chỉ số điện nước hàng tháng kèm ảnh chụp công tơ bắt buộc")
public class MeterReadingController {

    private final MeterReadingService meterReadingService;

    @GetMapping
    @Operation(summary = "Danh sách chỉ số điện nước theo khu trọ và kỳ chốt")
    public ResponseEntity<ApiResponse<List<MeterReadingResponse>>> listReadings(
            @RequestParam UUID buildingId,
            @RequestParam(required = false) String billingMonth,
            @RequestParam(required = false) UUID roomId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                meterReadingService.listReadings(buildingId, billingMonth, roomId, principal)
        ));
    }

    @GetMapping("/previous-index")
    @Operation(summary = "Gợi ý chỉ số cũ từ kỳ gần nhất của phòng")
    public ResponseEntity<ApiResponse<BigDecimal>> suggestPreviousIndex(
            @RequestParam UUID roomId,
            @RequestParam UUID serviceConfigId,
            @RequestParam String billingMonth,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                meterReadingService.suggestPreviousIndex(roomId, serviceConfigId, billingMonth, principal)
        ));
    }

    @PostMapping("/rooms/{roomId}/photo-presign")
    @Operation(summary = "Cấp Presigned PUT URL để upload ảnh chụp công tơ lên MinIO")
    public ResponseEntity<ApiResponse<PresignedPhotoUploadResponse>> presignMeterPhoto(
            @PathVariable UUID roomId,
            @Valid @RequestBody PresignedPhotoUploadRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                meterReadingService.createMeterPhotoPresignedUpload(roomId, request, principal)
        ));
    }

    @PostMapping
    @Operation(summary = "Ghi nhận chỉ số điện nước mới (bắt buộc ảnh công tơ, chặn số mới < số cũ)")
    public ResponseEntity<ApiResponse<MeterReadingResponse>> recordReading(
            @Valid @RequestBody RecordMeterReadingRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        MeterReadingResponse saved = meterReadingService.recordReading(request, principal);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(saved, "Chốt chỉ số công tơ thành công"));
    }
}
