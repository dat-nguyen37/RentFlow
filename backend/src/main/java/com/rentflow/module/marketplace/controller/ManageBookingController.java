package com.rentflow.module.marketplace.controller;

import com.rentflow.common.dto.ApiResponse;
import com.rentflow.module.marketplace.domain.BookingStatus;
import com.rentflow.module.marketplace.domain.BookingType;
import com.rentflow.module.marketplace.dto.BookingResponse;
import com.rentflow.module.marketplace.dto.CancelBookingRequest;
import com.rentflow.module.marketplace.dto.ConfirmBookingRequest;
import com.rentflow.module.marketplace.service.BookingService;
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
@RequestMapping("/api/v1/manage/bookings")
@RequiredArgsConstructor
@Tag(name = "Manage Bookings", description = "Quản lý yêu cầu xem phòng và cọc giữ chỗ cho Chủ trọ / Quản lý")
public class ManageBookingController {

    private final BookingService bookingService;

    @GetMapping
    @Operation(summary = "Danh sách yêu cầu xem phòng và cọc giữ chỗ theo khu trọ")
    public ResponseEntity<ApiResponse<List<BookingResponse>>> listBookings(
            @RequestParam(required = false) UUID buildingId,
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) BookingType bookingType,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(
                ApiResponse.ok(bookingService.listManageBookings(buildingId, status, bookingType, principal))
        );
    }

    @PatchMapping("/{bookingId}/confirm")
    @Operation(summary = "Xác nhận lịch hẹn xem phòng hoặc xác nhận đã nhận tiền cọc giữ chỗ")
    public ResponseEntity<ApiResponse<BookingResponse>> confirmBooking(
            @PathVariable UUID bookingId,
            @Valid @RequestBody(required = false) ConfirmBookingRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        BookingResponse updated = bookingService.confirmBooking(bookingId, request, principal);
        String msg = updated.bookingType() == BookingType.HOLD_DEPOSIT
                ? "Đã xác nhận nhận tiền cọc giữ chỗ"
                : "Đã xác nhận lịch hẹn xem phòng";
        return ResponseEntity.ok(ApiResponse.ok(updated, msg));
    }

    @PatchMapping("/{bookingId}/cancel")
    @Operation(summary = "Hủy yêu cầu xem/đặt phòng (tự động giải phóng phòng đang giữ chỗ về Trống)")
    public ResponseEntity<ApiResponse<BookingResponse>> cancelBooking(
            @PathVariable UUID bookingId,
            @Valid @RequestBody(required = false) CancelBookingRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        BookingResponse updated = bookingService.cancelBooking(bookingId, request, principal);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Đã hủy yêu cầu đặt phòng"));
    }
}
