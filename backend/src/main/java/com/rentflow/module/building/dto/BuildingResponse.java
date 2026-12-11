package com.rentflow.module.building.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record BuildingResponse(
        UUID id,
        UUID ownerId,
        String name,
        String code,
        String address,
        String ward,
        String district,
        String city,
        Integer totalFloors,
        String description,
        String bankCode,
        String bankAccountNumber,
        String bankAccountName,
        Integer billingDay,
        Integer paymentDueDays,
        Boolean isActive,
        long totalRooms,
        long availableRooms,
        long occupiedRooms,
        long holdingRooms,
        long maintenanceRooms,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {}
