package com.rentflow.module.marketplace.service;

import com.rentflow.common.exception.BusinessException;
import com.rentflow.common.exception.ErrorCode;
import com.rentflow.infrastructure.metrics.RentFlowMetrics;
import com.rentflow.module.auth.domain.User;
import com.rentflow.module.auth.repository.UserRepository;
import com.rentflow.module.building.domain.Building;
import com.rentflow.module.building.domain.Room;
import com.rentflow.module.building.domain.RoomStatus;
import com.rentflow.module.building.repository.BuildingRepository;
import com.rentflow.module.building.repository.RoomRepository;
import com.rentflow.module.building.service.BuildingAccessService;
import com.rentflow.module.marketplace.domain.BookingStatus;
import com.rentflow.module.marketplace.domain.BookingType;
import com.rentflow.module.marketplace.domain.RoomBooking;
import com.rentflow.module.marketplace.dto.BookingResponse;
import com.rentflow.module.marketplace.dto.CancelBookingRequest;
import com.rentflow.module.marketplace.dto.ConfirmBookingRequest;
import com.rentflow.module.marketplace.dto.CreateBookingRequest;
import com.rentflow.module.marketplace.repository.RoomBookingRepository;
import com.rentflow.security.UserPrincipal;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class BookingService {

    private static final Duration HOLD_LOCK_TTL = Duration.ofSeconds(15);
    private static final int DEFAULT_HOLD_HOURS = 24;
    private static final int CONFIRMED_HOLD_EXTENSION_HOURS = 48;
    private static final List<BookingStatus> ACTIVE_HOLD_STATUSES = List.of(
            BookingStatus.PENDING,
            BookingStatus.CONFIRMED
    );

    private final RoomBookingRepository roomBookingRepository;
    private final RoomRepository roomRepository;
    private final BuildingRepository buildingRepository;
    private final UserRepository userRepository;
    private final BuildingAccessService buildingAccessService;
    private final PublicListingService publicListingService;
    private final BookingLockService bookingLockService;
    private final TransactionTemplate transactionTemplate;
    private final RentFlowMetrics rentFlowMetrics;

    public BookingResponse createPublicBooking(UUID roomId, CreateBookingRequest request) {
        if (request.bookingType() == BookingType.HOLD_DEPOSIT) {
            return createHoldDepositWithLock(roomId, request);
        }
        return createViewingBooking(roomId, request);
    }

    @Transactional
    public BookingResponse createViewingBooking(UUID roomId, CreateBookingRequest request) {
        Room room = requireListedRoom(roomId);
        Building building = requireActiveBuilding(room.getBuildingId());

        if (room.getStatus() == RoomStatus.OCCUPIED) {
            throw new BusinessException(
                    ErrorCode.ROOM_NOT_AVAILABLE,
                    "Phòng này đã có người thuê, không thể đặt lịch xem"
            );
        }
        if (request.viewingScheduledAt() == null) {
            throw new BusinessException(
                    ErrorCode.VALIDATION_ERROR,
                    "Vui lòng chọn thời gian hẹn xem phòng"
            );
        }
        if (request.viewingScheduledAt().isBefore(OffsetDateTime.now().minusMinutes(5))) {
            throw new BusinessException(
                    ErrorCode.VALIDATION_ERROR,
                    "Thời gian hẹn xem phòng phải từ thời điểm hiện tại trở đi"
            );
        }

        RoomBooking booking = RoomBooking.builder()
                .buildingId(building.getId())
                .roomId(room.getId())
                .bookingType(BookingType.VIEWING)
                .status(BookingStatus.PENDING)
                .guestName(request.guestName().trim())
                .guestPhone(request.guestPhone().trim())
                .guestEmail(trimToNull(request.guestEmail()))
                .guestNote(trimToNull(request.guestNote()))
                .viewingScheduledAt(request.viewingScheduledAt())
                .holdDepositAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                .holdDepositPaid(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                .build();

        RoomBooking saved = roomBookingRepository.save(booking);
        rentFlowMetrics.recordBookingCreated(BookingType.VIEWING);
        return toResponse(saved, building, room, null);
    }

    private BookingResponse createHoldDepositWithLock(UUID roomId, CreateBookingRequest request) {
        String lockToken = UUID.randomUUID().toString();
        boolean acquired = bookingLockService.tryAcquireRoomHoldLock(roomId, lockToken, HOLD_LOCK_TTL);
        if (!acquired) {
            throw new BusinessException(
                    ErrorCode.CONCURRENCY_CONFLICT,
                    "Phòng này đang có khách khác thao tác giữ chỗ, vui lòng thử lại sau vài giây"
            );
        }
        try {
            return transactionTemplate.execute(status -> createHoldDepositInsideTx(roomId, request));
        } finally {
            bookingLockService.releaseRoomHoldLock(roomId, lockToken);
        }
    }

    private BookingResponse createHoldDepositInsideTx(UUID roomId, CreateBookingRequest request) {
        Room room = requireListedRoom(roomId);
        Building building = requireActiveBuilding(room.getBuildingId());

        if (room.getStatus() != RoomStatus.AVAILABLE) {
            throw new BusinessException(
                    ErrorCode.ROOM_NOT_AVAILABLE,
                    "Phòng hiện không còn trống (đang giữ chỗ hoặc đã cho thuê)"
            );
        }

        boolean alreadyHeld = roomBookingRepository.existsByRoomIdAndBookingTypeAndStatusIn(
                room.getId(),
                BookingType.HOLD_DEPOSIT,
                ACTIVE_HOLD_STATUSES
        );
        if (alreadyHeld) {
            throw new BusinessException(
                    ErrorCode.ROOM_NOT_AVAILABLE,
                    "Phòng đã có yêu cầu giữ chỗ đang hiệu lực"
            );
        }

        BigDecimal holdAmount = request.holdDepositAmount() != null
                && request.holdDepositAmount().compareTo(BigDecimal.ZERO) > 0
                ? request.holdDepositAmount().setScale(2, RoundingMode.HALF_UP)
                : publicListingService.resolveSuggestedHoldDeposit(room);

        int holdHours = request.holdHours() != null ? request.holdHours() : DEFAULT_HOLD_HOURS;
        OffsetDateTime expiresAt = OffsetDateTime.now().plusHours(holdHours);

        // Optimistic Locking (@Version on Room) guards against race conditions at DB commit time.
        room.setStatus(RoomStatus.HOLDING);
        Room savedRoom = roomRepository.saveAndFlush(room);

        RoomBooking booking = RoomBooking.builder()
                .buildingId(building.getId())
                .roomId(savedRoom.getId())
                .bookingType(BookingType.HOLD_DEPOSIT)
                .status(BookingStatus.PENDING)
                .guestName(request.guestName().trim())
                .guestPhone(request.guestPhone().trim())
                .guestEmail(trimToNull(request.guestEmail()))
                .guestNote(trimToNull(request.guestNote()))
                .holdDepositAmount(holdAmount)
                .holdDepositPaid(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                .holdExpiresAt(expiresAt)
                .build();

        RoomBooking saved = roomBookingRepository.save(booking);
        rentFlowMetrics.recordBookingCreated(BookingType.HOLD_DEPOSIT);
        return toResponse(saved, building, savedRoom, null);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> listManageBookings(
            UUID buildingId,
            BookingStatus status,
            BookingType bookingType,
            UserPrincipal principal
    ) {
        List<Building> accessibleBuildings;
        if (buildingId != null) {
            accessibleBuildings = List.of(buildingAccessService.requireBuildingAccess(buildingId, principal));
        } else {
            accessibleBuildings = buildingAccessService.listAccessibleBuildings(principal);
        }

        if (accessibleBuildings.isEmpty()) {
            return List.of();
        }

        Map<UUID, Building> buildingsById = accessibleBuildings.stream()
                .collect(Collectors.toMap(Building::getId, Function.identity()));

        List<RoomBooking> bookings = buildingId != null
                ? roomBookingRepository.findByBuildingIdOrderByCreatedAtDesc(buildingId)
                : roomBookingRepository.findByBuildingIdInOrderByCreatedAtDesc(buildingsById.keySet());

        List<RoomBooking> filtered = bookings.stream()
                .filter(b -> status == null || b.getStatus() == status)
                .filter(b -> bookingType == null || b.getBookingType() == bookingType)
                .toList();

        if (filtered.isEmpty()) {
            return List.of();
        }

        Set<UUID> roomIds = filtered.stream().map(RoomBooking::getRoomId).collect(Collectors.toSet());
        Map<UUID, Room> roomsById = roomRepository.findAllById(roomIds)
                .stream()
                .collect(Collectors.toMap(Room::getId, Function.identity()));

        Set<UUID> confirmerIds = filtered.stream()
                .map(RoomBooking::getConfirmedBy)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<UUID, User> usersById = confirmerIds.isEmpty()
                ? Map.of()
                : userRepository.findAllById(confirmerIds)
                        .stream()
                        .collect(Collectors.toMap(User::getId, Function.identity()));

        return filtered.stream()
                .map(b -> toResponse(
                        b,
                        buildingsById.get(b.getBuildingId()),
                        roomsById.get(b.getRoomId()),
                        b.getConfirmedBy() != null ? usersById.get(b.getConfirmedBy()) : null
                ))
                .toList();
    }

    @Transactional
    public BookingResponse confirmBooking(
            UUID bookingId,
            ConfirmBookingRequest request,
            UserPrincipal principal
    ) {
        RoomBooking booking = roomBookingRepository.findById(bookingId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy yêu cầu đặt phòng"));
        Building building = buildingAccessService.requireBuildingAccess(booking.getBuildingId(), principal);
        Room room = roomRepository.findById(booking.getRoomId())
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy phòng"));

        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new BusinessException(
                    ErrorCode.BOOKING_INVALID_STATE,
                    "Chỉ có thể xác nhận yêu cầu đang ở trạng thái Chờ xác nhận"
            );
        }

        OffsetDateTime now = OffsetDateTime.now();

        if (booking.getBookingType() == BookingType.HOLD_DEPOSIT) {
            if (booking.getHoldExpiresAt() != null && booking.getHoldExpiresAt().isBefore(now)) {
                throw new BusinessException(
                        ErrorCode.BOOKING_INVALID_STATE,
                        "Đơn giữ chỗ này đã quá hạn thanh toán cọc"
                );
            }
            BigDecimal paid = (request != null && request.holdDepositPaid() != null)
                    ? request.holdDepositPaid().setScale(2, RoundingMode.HALF_UP)
                    : booking.getHoldDepositAmount();
            booking.setHoldDepositPaid(paid);

            // Extend hold window after deposit is confirmed so landlord can prepare the e-contract.
            OffsetDateTime extendedExpiry = now.plusHours(CONFIRMED_HOLD_EXTENSION_HOURS);
            if (booking.getHoldExpiresAt() == null || extendedExpiry.isAfter(booking.getHoldExpiresAt())) {
                booking.setHoldExpiresAt(extendedExpiry);
            }

            if (room.getStatus() == RoomStatus.AVAILABLE) {
                room.setStatus(RoomStatus.HOLDING);
                roomRepository.save(room);
            }
        }

        if (request != null && request.note() != null && !request.note().isBlank()) {
            String existingNote = booking.getGuestNote();
            booking.setGuestNote(
                    existingNote == null || existingNote.isBlank()
                            ? request.note().trim()
                            : existingNote + "\n[Xác nhận] " + request.note().trim()
            );
        }

        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setConfirmedBy(principal.getId());
        booking.setConfirmedAt(now);

        RoomBooking saved = roomBookingRepository.save(booking);
        User confirmer = userRepository.findById(principal.getId()).orElse(null);
        return toResponse(saved, building, room, confirmer);
    }

    @Transactional
    public BookingResponse cancelBooking(
            UUID bookingId,
            CancelBookingRequest request,
            UserPrincipal principal
    ) {
        RoomBooking booking = roomBookingRepository.findById(bookingId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy yêu cầu đặt phòng"));
        Building building = buildingAccessService.requireBuildingAccess(booking.getBuildingId(), principal);
        Room room = roomRepository.findById(booking.getRoomId())
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy phòng"));

        if (booking.getStatus() != BookingStatus.PENDING && booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new BusinessException(
                    ErrorCode.BOOKING_INVALID_STATE,
                    "Không thể hủy yêu cầu ở trạng thái hiện tại"
            );
        }

        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancelledReason(
                request != null && request.reason() != null && !request.reason().isBlank()
                        ? request.reason().trim()
                        : "Hủy bởi Chủ trọ / Quản lý"
        );

        RoomBooking saved = roomBookingRepository.save(booking);

        if (booking.getBookingType() == BookingType.HOLD_DEPOSIT && room.getStatus() == RoomStatus.HOLDING) {
            boolean hasOtherActiveHold = roomBookingRepository.existsByRoomIdAndBookingTypeAndStatusIn(
                    room.getId(),
                    BookingType.HOLD_DEPOSIT,
                    ACTIVE_HOLD_STATUSES
            );
            if (!hasOtherActiveHold) {
                room.setStatus(RoomStatus.AVAILABLE);
                roomRepository.save(room);
            }
        }

        User confirmer = booking.getConfirmedBy() != null
                ? userRepository.findById(booking.getConfirmedBy()).orElse(null)
                : null;
        return toResponse(saved, building, room, confirmer);
    }

    @Transactional
    public int releaseExpiredHoldBookings() {
        OffsetDateTime now = OffsetDateTime.now();
        List<RoomBooking> expiredBookings = roomBookingRepository.findByBookingTypeAndStatusInAndHoldExpiresAtBefore(
                BookingType.HOLD_DEPOSIT,
                ACTIVE_HOLD_STATUSES,
                now
        );
        if (expiredBookings.isEmpty()) {
            return 0;
        }

        int releasedCount = 0;
        for (RoomBooking booking : expiredBookings) {
            booking.setStatus(BookingStatus.EXPIRED);
            roomBookingRepository.save(booking);

            roomRepository.findById(booking.getRoomId()).ifPresent(room -> {
                if (room.getStatus() == RoomStatus.HOLDING) {
                    boolean hasOtherActiveHold = roomBookingRepository.existsByRoomIdAndBookingTypeAndStatusIn(
                            room.getId(),
                            BookingType.HOLD_DEPOSIT,
                            ACTIVE_HOLD_STATUSES
                    );
                    if (!hasOtherActiveHold) {
                        room.setStatus(RoomStatus.AVAILABLE);
                        roomRepository.save(room);
                    }
                }
            });
            releasedCount++;
        }
        return releasedCount;
    }

    private Room requireListedRoom(UUID roomId) {
        return roomRepository.findById(roomId)
                .filter(r -> Boolean.TRUE.equals(r.getIsListed()))
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Phòng không tồn tại hoặc chưa mở đăng tin"));
    }

    private Building requireActiveBuilding(UUID buildingId) {
        return buildingRepository.findById(buildingId)
                .filter(b -> Boolean.TRUE.equals(b.getIsActive()))
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Khu trọ hiện không hoạt động"));
    }

    private BookingResponse toResponse(RoomBooking booking, Building building, Room room, User confirmer) {
        return new BookingResponse(
                booking.getId(),
                booking.getBuildingId(),
                building != null ? building.getName() : "—",
                building != null ? building.getCode() : "—",
                booking.getRoomId(),
                room != null ? room.getRoomNumber() : "—",
                room != null ? room.getStatus() : null,
                room != null ? room.getBaseRent() : BigDecimal.ZERO,
                booking.getBookingType(),
                booking.getStatus(),
                booking.getGuestName(),
                booking.getGuestPhone(),
                booking.getGuestEmail(),
                booking.getGuestNote(),
                booking.getViewingScheduledAt(),
                booking.getHoldDepositAmount(),
                booking.getHoldDepositPaid(),
                booking.getHoldExpiresAt(),
                booking.getConfirmedBy(),
                confirmer != null ? confirmer.getFullName() : null,
                booking.getConfirmedAt(),
                booking.getCancelledReason(),
                booking.getCreatedAt(),
                booking.getUpdatedAt()
        );
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
