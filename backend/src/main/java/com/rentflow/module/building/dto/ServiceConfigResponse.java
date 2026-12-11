package com.rentflow.module.building.dto;

import com.rentflow.module.building.domain.PricingModel;
import com.rentflow.module.building.domain.ServiceType;
import com.rentflow.module.building.domain.TierRule;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record ServiceConfigResponse(
        UUID id,
        UUID buildingId,
        ServiceType serviceType,
        String name,
        PricingModel pricingModel,
        BigDecimal unitPrice,
        String unitLabel,
        List<TierRule> tierRules,
        Boolean isMandatory,
        Boolean isActive,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {}
