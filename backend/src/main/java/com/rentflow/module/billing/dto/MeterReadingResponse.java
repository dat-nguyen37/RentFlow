package com.rentflow.module.billing.dto;

import com.rentflow.module.building.domain.ServiceType;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record MeterReadingResponse(
        UUID id,
        UUID buildingId,
        UUID roomId,
        String roomNumber,
        UUID serviceConfigId,
        String serviceName,
        ServiceType serviceType,
        String unitLabel,
        String billingMonth,
        BigDecimal previousIndex,
        BigDecimal currentIndex,
        BigDecimal usageAmount,
        String photoKey,
        String photoUrl,
        UUID recordedBy,
        String recordedByName,
        OffsetDateTime recordedAt,
        String notes
) {}
