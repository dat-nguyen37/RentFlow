package com.rentflow.module.marketplace.controller;

import com.rentflow.common.dto.ApiResponse;
import com.rentflow.common.dto.PageResponse;
import com.rentflow.module.marketplace.domain.BookingType;
import com.rentflow.module.marketplace.dto.BookingResponse;
import com.rentflow.module.marketplace.dto.CreateBookingRequest;
import com.rentflow.module.marketplace.dto.MarketplaceFiltersResponse;
import com.rentflow.module.marketplace.dto.PublicRoomDetailResponse;
import com.rentflow.module.marketplace.dto.PublicRoomSummaryResponse;
import com.rentflow.module.marketplace.service.BookingService;
import com.rentflow.module.marketplace.service.PublicListingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public")
@RequiredArgsConstructor
@Tag(name = "Public Marketplace", description = "Tìm phòng công khai, xem chi tiết phòng và gửi yêu cầu xem/cọc giữ chỗ")
public class PublicMarketplaceController {

    private final PublicListingService publicListingService;
    private final BookingService bookingService;

    @GetMapping("/rooms")
    @Operation(summary = "Tìm kiếm phòng trọ đang đăng tin công khai")
    public ResponseEntity<ApiResponse<PageResponse<PublicRoomSummaryResponse>>> searchRooms(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String district,
            @RequestParam(required = false) BigDecimal minRent,
            @RequestParam(required = false) BigDecimal maxRent,
            @RequestParam(required = false) BigDecimal minArea,
            @RequestParam(required = false) List<String> amenities,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        PageResponse<PublicRoomSummaryResponse> result = publicListingService.searchListings(
                keyword,
                city,
                district,
                minRent,
                maxRent,
                minArea,
                amenities,
                page,
                size
        );
        return ResponseEntity.ok(ApiResponse.ok(result));
    }

    @GetMapping("/rooms/filters")
    @Operation(summary = "Lấy danh sách Thành phố / Quận huyện đang có phòng đăng tin")
    public ResponseEntity<ApiResponse<MarketplaceFiltersResponse>> getFilterOptions() {
        return ResponseEntity.ok(ApiResponse.ok(publicListingService.getFilterOptions()));
    }

    @GetMapping("/rooms/{roomId}")
    @Operation(summary = "Xem chi tiết tin đăng phòng (kèm bảng giá dịch vụ và tài sản bàn giao)")
    public ResponseEntity<ApiResponse<PublicRoomDetailResponse>> getRoomDetail(@PathVariable UUID roomId) {
        return ResponseEntity.ok(ApiResponse.ok(publicListingService.getListingDetail(roomId)));
    }

    @PostMapping("/rooms/{roomId}/bookings")
    @Operation(summary = "Đặt lịch xem phòng (VIEWING) hoặc Đặt cọc giữ chỗ (HOLD_DEPOSIT)")
    public ResponseEntity<ApiResponse<BookingResponse>> createBooking(
            @PathVariable UUID roomId,
            @Valid @RequestBody CreateBookingRequest request
    ) {
        BookingResponse created = bookingService.createPublicBooking(roomId, request);
        String msg = request.bookingType() == BookingType.HOLD_DEPOSIT
                ? "Đã tạo yêu cầu đặt cọc giữ chỗ thành công. Phòng đã được tạm khóa cho bạn!"
                : "Đã gửi yêu cầu đặt lịch xem phòng thành công. Chủ trọ sẽ liên hệ xác nhận sớm nhất!";
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(created, msg));
    }
}
