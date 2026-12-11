package com.rentflow.module.building.dto;

import com.rentflow.module.building.domain.AssetCondition;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record RoomAssetResponse(
        UUID id,
        UUID roomId,
        String name,
        String category,
        Integer quantity,
        AssetCondition condition,
        BigDecimal purchaseValue,
        BigDecimal compensationValue,
        String notes,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {}
