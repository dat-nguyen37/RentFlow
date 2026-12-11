package com.rentflow.module.building.dto;

import com.rentflow.module.building.domain.RoomStatus;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record RoomResponse(
        UUID id,
        UUID buildingId,
        String roomNumber,
        Integer floor,
        BigDecimal areaSqm,
        BigDecimal baseRent,
        BigDecimal defaultDeposit,
        Integer maxOccupants,
        RoomStatus status,
        Boolean isListed,
        String listingTitle,
        String description,
        List<String> amenities,
        List<String> photos,
        long assetCount,
        Long version,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {}
