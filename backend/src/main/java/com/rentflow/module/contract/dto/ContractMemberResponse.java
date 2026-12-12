package com.rentflow.module.contract.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record ContractMemberResponse(
        UUID id,
        UUID contractId,
        String fullName,
        String phone,
        String identityNumber,
        LocalDate dateOfBirth,
        Boolean isPrimaryTenant,
        String idCardFrontKey,
        String idCardFrontUrl,
        String idCardBackKey,
        String idCardBackUrl,
        LocalDate moveInDate,
        LocalDate moveOutDate,
        Boolean isActive,
        OffsetDateTime createdAt
) {}
