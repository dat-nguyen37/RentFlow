package com.rentflow.module.building.dto;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

public record BuildingStaffResponse(
        UUID id,
        UUID buildingId,
        UUID userId,
        String fullName,
        String email,
        String phone,
        String role,
        Map<String, Object> permissions,
        OffsetDateTime createdAt
) {}
