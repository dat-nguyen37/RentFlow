package com.rentflow.module.marketplace.dto;

import com.rentflow.module.building.domain.RoomStatus;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record PublicRoomSummaryResponse(
        UUID id,
        UUID buildingId,
        String buildingName,
        String buildingCode,
        String address,
        String ward,
        String district,
        String city,
        String roomNumber,
        Integer floor,
        BigDecimal areaSqm,
        BigDecimal baseRent,
        BigDecimal defaultDeposit,
        Integer maxOccupants,
        RoomStatus status,
        String listingTitle,
        String description,
        List<String> amenities,
        List<String> photos,
        OffsetDateTime updatedAt
) {}
