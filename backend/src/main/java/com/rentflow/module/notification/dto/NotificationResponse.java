package com.rentflow.module.notification.dto;

import com.rentflow.module.notification.domain.NotificationType;
import java.time.OffsetDateTime;
import java.util.UUID;

public record NotificationResponse(
        UUID id,
        NotificationType type,
        String title,
        String content,
        String referenceType,
        UUID referenceId,
        Boolean isRead,
        OffsetDateTime readAt,
        OffsetDateTime createdAt
) {}
