package com.rentflow.module.marketplace.repository;

import com.rentflow.module.marketplace.domain.BookingStatus;
import com.rentflow.module.marketplace.domain.BookingType;
import com.rentflow.module.marketplace.domain.RoomBooking;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoomBookingRepository extends JpaRepository<RoomBooking, UUID> {

    List<RoomBooking> findByBuildingIdInOrderByCreatedAtDesc(Collection<UUID> buildingIds);

    List<RoomBooking> findByBuildingIdOrderByCreatedAtDesc(UUID buildingId);

    boolean existsByRoomIdAndBookingTypeAndStatusIn(
            UUID roomId,
            BookingType bookingType,
            Collection<BookingStatus> statuses
    );

    List<RoomBooking> findByBookingTypeAndStatusInAndHoldExpiresAtBefore(
            BookingType bookingType,
            Collection<BookingStatus> statuses,
            OffsetDateTime cutoff
    );
}
