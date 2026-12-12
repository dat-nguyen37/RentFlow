package com.rentflow.module.notification.controller;

import com.rentflow.common.dto.ApiResponse;
import com.rentflow.common.exception.BusinessException;
import com.rentflow.common.exception.ErrorCode;
import com.rentflow.module.notification.domain.InAppNotification;
import com.rentflow.module.notification.dto.NotificationResponse;
import com.rentflow.module.notification.repository.InAppNotificationRepository;
import com.rentflow.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "Thông báo In-App cho Chủ trọ và Khách thuê")
public class NotificationController {

    private final InAppNotificationRepository notificationRepository;

    @GetMapping
    @Operation(summary = "Danh sách thông báo của tài khoản hiện tại")
    public ResponseEntity<ApiResponse<List<NotificationResponse>>> listMyNotifications(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        List<NotificationResponse> items = notificationRepository
                .findByUserIdOrderByCreatedAtDesc(principal.getId())
                .stream()
                .map(this::toResponse)
                .toList();
        return ResponseEntity.ok(ApiResponse.ok(items));
    }

    @PatchMapping("/{notificationId}/read")
    @Transactional
    @Operation(summary = "Đánh dấu một thông báo là đã đọc")
    public ResponseEntity<ApiResponse<NotificationResponse>> markRead(
            @PathVariable UUID notificationId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        InAppNotification notif = notificationRepository.findById(notificationId)
                .filter(n -> n.getUserId().equals(principal.getId()))
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy thông báo"));
        notif.setIsRead(true);
        notif.setReadAt(OffsetDateTime.now());
        return ResponseEntity.ok(ApiResponse.ok(toResponse(notificationRepository.save(notif))));
    }

    private NotificationResponse toResponse(InAppNotification n) {
        return new NotificationResponse(
                n.getId(),
                n.getType(),
                n.getTitle(),
                n.getContent(),
                n.getReferenceType(),
                n.getReferenceId(),
                n.getIsRead(),
                n.getReadAt(),
                n.getCreatedAt()
        );
    }
}
