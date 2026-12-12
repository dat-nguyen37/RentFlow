package com.rentflow.module.marketplace.dto;

import com.rentflow.module.building.domain.RoomStatus;
import com.rentflow.module.marketplace.domain.BookingStatus;
import com.rentflow.module.marketplace.domain.BookingType;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record BookingResponse(
        UUID id,
        UUID buildingId,
        String buildingName,
        String buildingCode,
        UUID roomId,
        String roomNumber,
        RoomStatus roomStatus,
        BigDecimal roomBaseRent,
        BookingType bookingType,
        BookingStatus status,
        String guestName,
        String guestPhone,
        String guestEmail,
        String guestNote,
        OffsetDateTime viewingScheduledAt,
        BigDecimal holdDepositAmount,
        BigDecimal holdDepositPaid,
        OffsetDateTime holdExpiresAt,
        UUID confirmedBy,
        String confirmedByName,
        OffsetDateTime confirmedAt,
        String cancelledReason,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {}
