package com.rentflow.module.building.service;

import com.rentflow.common.exception.BusinessException;
import com.rentflow.common.exception.ErrorCode;
import com.rentflow.common.port.PresignedUploadPort;
import com.rentflow.config.MinioProperties;
import com.rentflow.module.building.domain.Room;
import com.rentflow.module.building.dto.PresignedPhotoUploadRequest;
import com.rentflow.module.building.dto.PresignedPhotoUploadResponse;
import com.rentflow.security.UserPrincipal;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RoomPhotoUploadService {

    private static final Duration PRESIGN_TTL = Duration.ofMinutes(10);
    private static final Map<String, String> ALLOWED_CONTENT_TYPES = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp"
    );

    private final RoomService roomService;
    private final PresignedUploadPort presignedUploadPort;
    private final MinioProperties minioProperties;

    public PresignedPhotoUploadResponse createPresignedUploadUrl(
            UUID roomId,
            PresignedPhotoUploadRequest request,
            UserPrincipal principal
    ) {
        Room room = roomService.requireRoomWithAccess(roomId, principal);
        String contentType = request.contentType().trim().toLowerCase(Locale.ROOT);
        String extension = ALLOWED_CONTENT_TYPES.get(contentType);
        if (extension == null) {
            throw new BusinessException(
                    ErrorCode.INVALID_FILE_TYPE,
                    "Chỉ hỗ trợ ảnh định dạng JPEG, PNG hoặc WebP"
            );
        }

        String objectKey = String.format(
                "buildings/%s/rooms/%s/%s.%s",
                room.getBuildingId(),
                room.getId(),
                UUID.randomUUID(),
                extension
        );

        String bucket = minioProperties.getBuckets().getRoomPhotos();
        PresignedUploadPort.PresignedUrlResult result =
                presignedUploadPort.generatePutUrl(bucket, objectKey, contentType, PRESIGN_TTL);

        return new PresignedPhotoUploadResponse(result.uploadUrl(), result.objectKey(), result.publicUrl());
    }
}
