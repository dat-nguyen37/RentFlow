package com.rentflow.module.marketplace.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.rentflow.common.exception.BusinessException;
import com.rentflow.common.exception.ErrorCode;
import com.rentflow.infrastructure.metrics.RentFlowMetrics;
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
import com.rentflow.module.marketplace.dto.CreateBookingRequest;
import com.rentflow.module.marketplace.repository.RoomBookingRepository;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock
    private RoomBookingRepository roomBookingRepository;
    @Mock
    private RoomRepository roomRepository;
    @Mock
    private BuildingRepository buildingRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private BuildingAccessService buildingAccessService;
    @Mock
    private PublicListingService publicListingService;
    @Mock
    private BookingLockService bookingLockService;
    @Mock
    private TransactionTemplate transactionTemplate;
    @Mock
    private RentFlowMetrics rentFlowMetrics;

    @InjectMocks
    private BookingService bookingService;

    private UUID buildingId;
    private UUID roomId;
    private Building building;
    private Room room;

    @BeforeEach
    void setUp() {
        buildingId = UUID.randomUUID();
        roomId = UUID.randomUUID();

        building = Building.builder().name("Khu A").code("KA").isActive(true).build();
        building.setId(buildingId);

        room = Room.builder()
                .buildingId(buildingId)
                .roomNumber("P.101")
                .baseRent(new BigDecimal("3500000"))
                .defaultDeposit(new BigDecimal("3500000"))
                .status(RoomStatus.AVAILABLE)
                .isListed(true)
                .build();
        room.setId(roomId);

        lenient().when(transactionTemplate.execute(any())).thenAnswer(inv -> {
            TransactionCallback<?> callback = inv.getArgument(0);
            return callback.doInTransaction(null);
        });
    }

    @Test
    @DisplayName("HOLD_DEPOSIT rejects concurrent request when Redis room hold lock is busy")
    void holdDepositRejectedWhenRedisLockBusy() {
        when(bookingLockService.tryAcquireRoomHoldLock(eq(roomId), any(), any(Duration.class)))
                .thenReturn(false);

        CreateBookingRequest req = new CreateBookingRequest(
                BookingType.HOLD_DEPOSIT, "Nguyen Van A", "0901234567", null, null, null,
                new BigDecimal("500000"), 24
        );

        assertThatThrownBy(() -> bookingService.createPublicBooking(roomId, req))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ErrorCode.CONCURRENCY_CONFLICT);

        verify(roomRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("HOLD_DEPOSIT locks available room to HOLDING and releases Redis lock after commit")
    void holdDepositSuccessLocksRoom() {
        when(bookingLockService.tryAcquireRoomHoldLock(eq(roomId), any(), any(Duration.class)))
                .thenReturn(true);
        when(roomRepository.findById(roomId)).thenReturn(Optional.of(room));
        when(buildingRepository.findById(buildingId)).thenReturn(Optional.of(building));
        when(roomBookingRepository.existsByRoomIdAndBookingTypeAndStatusIn(eq(roomId), eq(BookingType.HOLD_DEPOSIT), any()))
                .thenReturn(false);
        when(roomRepository.saveAndFlush(any(Room.class))).thenAnswer(inv -> inv.getArgument(0));
        when(roomBookingRepository.save(any(RoomBooking.class))).thenAnswer(inv -> {
            RoomBooking b = inv.getArgument(0);
            b.setId(UUID.randomUUID());
            return b;
        });

        CreateBookingRequest req = new CreateBookingRequest(
                BookingType.HOLD_DEPOSIT, "Tran Thi B", "0912345678", "b@test.vn", null, null,
                new BigDecimal("500000"), 24
        );

        BookingResponse response = bookingService.createPublicBooking(roomId, req);

        assertThat(room.getStatus()).isEqualTo(RoomStatus.HOLDING);
        assertThat(response.status()).isEqualTo(BookingStatus.PENDING);
        assertThat(response.holdDepositAmount()).isEqualByComparingTo("500000.00");
        verify(bookingLockService).releaseRoomHoldLock(eq(roomId), any());
    }

    @Test
    @DisplayName("releaseExpiredHoldBookings marks overdue holds EXPIRED and frees HOLDING room")
    void releaseExpiredHoldBookingsFreesRoom() {
        room.setStatus(RoomStatus.HOLDING);
        RoomBooking expired = RoomBooking.builder()
                .buildingId(buildingId)
                .roomId(roomId)
                .bookingType(BookingType.HOLD_DEPOSIT)
                .status(BookingStatus.PENDING)
                .holdExpiresAt(OffsetDateTime.now().minusHours(2))
                .build();
        expired.setId(UUID.randomUUID());

        when(roomBookingRepository.findByBookingTypeAndStatusInAndHoldExpiresAtBefore(
                eq(BookingType.HOLD_DEPOSIT), any(), any()))
                .thenReturn(List.of(expired));
        when(roomRepository.findById(roomId)).thenReturn(Optional.of(room));
        when(roomBookingRepository.existsByRoomIdAndBookingTypeAndStatusIn(eq(roomId), eq(BookingType.HOLD_DEPOSIT), any()))
                .thenReturn(false);

        int count = bookingService.releaseExpiredHoldBookings();

        assertThat(count).isEqualTo(1);
        assertThat(expired.getStatus()).isEqualTo(BookingStatus.EXPIRED);
        assertThat(room.getStatus()).isEqualTo(RoomStatus.AVAILABLE);
    }
}
