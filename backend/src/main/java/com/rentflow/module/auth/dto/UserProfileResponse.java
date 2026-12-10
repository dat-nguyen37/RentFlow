package com.rentflow.module.auth.dto;

import com.rentflow.module.auth.domain.UserRole;
import com.rentflow.module.auth.domain.UserStatus;
import java.time.OffsetDateTime;
import java.util.UUID;

public record UserProfileResponse(
        UUID id,
        String fullName,
        String email,
        String phone,
        UserRole role,
        UserStatus status,
        String avatarUrl,
        String identityNumber,
        String address,
        OffsetDateTime createdAt
) {}
