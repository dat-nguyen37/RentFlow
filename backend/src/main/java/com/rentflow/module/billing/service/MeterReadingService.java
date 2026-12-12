package com.rentflow.module.billing.service;

import com.rentflow.common.exception.BusinessException;
import com.rentflow.common.exception.ErrorCode;
import com.rentflow.common.port.PresignedUploadPort;
import com.rentflow.config.MinioProperties;
import com.rentflow.module.auth.domain.User;
import com.rentflow.module.auth.repository.UserRepository;
import com.rentflow.module.billing.domain.MeterReading;
import com.rentflow.module.billing.dto.MeterReadingResponse;
import com.rentflow.module.billing.dto.RecordMeterReadingRequest;
import com.rentflow.module.billing.repository.MeterReadingRepository;
import com.rentflow.module.building.domain.PricingModel;
import com.rentflow.module.building.domain.Room;
import com.rentflow.module.building.domain.ServiceConfig;
import com.rentflow.module.building.dto.PresignedPhotoUploadRequest;
import com.rentflow.module.building.dto.PresignedPhotoUploadResponse;
import com.rentflow.module.building.repository.RoomRepository;
import com.rentflow.module.building.repository.ServiceConfigRepository;
import com.rentflow.module.building.service.BuildingAccessService;
import com.rentflow.security.UserPrincipal;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MeterReadingService {

    private static final Duration PRESIGN_TTL = Duration.ofMinutes(15);
    private static final Map<String, String> ALLOWED_CONTENT_TYPES = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp"
    );

    private final MeterReadingRepository meterReadingRepository;
    private final RoomRepository roomRepository;
    private final ServiceConfigRepository serviceConfigRepository;
    private final UserRepository userRepository;
    private final BuildingAccessService buildingAccessService;
    private final PresignedUploadPort presignedUploadPort;
    private final MinioProperties minioProperties;

    public PresignedPhotoUploadResponse createMeterPhotoPresignedUpload(
            UUID roomId,
            PresignedPhotoUploadRequest request,
            UserPrincipal principal
    ) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy phòng trọ"));
        buildingAccessService.requireBuildingAccess(room.getBuildingId(), principal);

        String contentType = request.contentType().trim().toLowerCase(Locale.ROOT);
        String ext = ALLOWED_CONTENT_TYPES.get(contentType);
        if (ext == null) {
            throw new BusinessException(ErrorCode.INVALID_FILE_TYPE, "Chỉ hỗ trợ ảnh chụp công tơ định dạng JPEG, PNG hoặc WebP");
        }

        String objectKey = String.format(
                "buildings/%s/rooms/%s/meters/%s.%s",
                room.getBuildingId(),
                room.getId(),
                UUID.randomUUID(),
                ext
        );
        String bucket = minioProperties.getBuckets().getMeterPhotos();
        PresignedUploadPort.PresignedUrlResult result =
                presignedUploadPort.generatePutUrl(bucket, objectKey, contentType, PRESIGN_TTL);
        return new PresignedPhotoUploadResponse(result.uploadUrl(), result.objectKey(), result.publicUrl());
    }

    @Transactional(readOnly = true)
    public BigDecimal suggestPreviousIndex(
            UUID roomId,
            UUID serviceConfigId,
            String billingMonth,
            UserPrincipal principal
    ) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy phòng trọ"));
        buildingAccessService.requireBuildingAccess(room.getBuildingId(), principal);

        return meterReadingRepository
                .findFirstByRoomIdAndServiceConfigIdAndBillingMonthLessThanOrderByBillingMonthDesc(
                        roomId, serviceConfigId, billingMonth
                )
                .map(MeterReading::getCurrentIndex)
                .orElse(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
    }

    @Transactional
    public MeterReadingResponse recordReading(RecordMeterReadingRequest request, UserPrincipal principal) {
        Room room = roomRepository.findById(request.roomId())
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy phòng trọ"));
        buildingAccessService.requireBuildingAccess(room.getBuildingId(), principal);

        ServiceConfig serviceConfig = serviceConfigRepository.findById(request.serviceConfigId())
                .filter(s -> s.getBuildingId().equals(room.getBuildingId()))
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy cấu hình dịch vụ công tơ"));

        if (serviceConfig.getPricingModel() != PricingModel.METER
                && serviceConfig.getPricingModel() != PricingModel.TIERED) {
            throw new BusinessException(
                    ErrorCode.VALIDATION_ERROR,
                    "Dịch vụ này không sử dụng phương thức chốt chỉ số đồng hồ (METER / TIERED)"
            );
        }

        BigDecimal prev = request.previousIndex().setScale(2, RoundingMode.HALF_UP);
        BigDecimal curr = request.currentIndex().setScale(2, RoundingMode.HALF_UP);
        if (curr.compareTo(prev) < 0) {
            throw new BusinessException(
                    ErrorCode.VALIDATION_ERROR,
                    "Chỉ số mới (" + curr + ") không được nhỏ hơn chỉ số cũ (" + prev + ")"
            );
        }
        BigDecimal usage = curr.subtract(prev).setScale(2, RoundingMode.HALF_UP);

        MeterReading reading = meterReadingRepository
                .findByRoomIdAndServiceConfigIdAndBillingMonth(room.getId(), serviceConfig.getId(), request.billingMonth())
                .map(existing -> {
                    existing.setPreviousIndex(prev);
                    existing.setCurrentIndex(curr);
                    existing.setUsageAmount(usage);
                    existing.setPhotoKey(request.photoKey().trim());
                    existing.setRecordedBy(principal.getId());
                    existing.setRecordedAt(OffsetDateTime.now());
                    existing.setNotes(trimToNull(request.notes()));
                    return existing;
                })
                .orElseGet(() -> MeterReading.builder()
                        .buildingId(room.getBuildingId())
                        .roomId(room.getId())
                        .serviceConfigId(serviceConfig.getId())
                        .billingMonth(request.billingMonth())
                        .previousIndex(prev)
                        .currentIndex(curr)
                        .usageAmount(usage)
                        .photoKey(request.photoKey().trim())
                        .recordedBy(principal.getId())
                        .recordedAt(OffsetDateTime.now())
                        .notes(trimToNull(request.notes()))
                        .build());

        MeterReading saved = meterReadingRepository.save(reading);
        User recorder = userRepository.findById(principal.getId()).orElse(null);
        return toResponse(saved, room, serviceConfig, recorder);
    }

    @Transactional(readOnly = true)
    public List<MeterReadingResponse> listReadings(
            UUID buildingId,
            String billingMonth,
            UUID roomId,
            UserPrincipal principal
    ) {
        buildingAccessService.requireBuildingAccess(buildingId, principal);
        List<MeterReading> readings = (billingMonth != null && !billingMonth.isBlank())
                ? meterReadingRepository.findByBuildingIdAndBillingMonthOrderByRecordedAtDesc(buildingId, billingMonth)
                : meterReadingRepository.findByBuildingIdOrderByBillingMonthDescRecordedAtDesc(buildingId);

        List<MeterReading> filtered = readings.stream()
                .filter(r -> roomId == null || r.getRoomId().equals(roomId))
                .toList();
        if (filtered.isEmpty()) {
            return List.of();
        }

        Set<UUID> roomIds = filtered.stream().map(MeterReading::getRoomId).collect(Collectors.toSet());
        Map<UUID, Room> roomsById = roomRepository.findAllById(roomIds)
                .stream()
                .collect(Collectors.toMap(Room::getId, Function.identity()));

        Set<UUID> svcIds = filtered.stream().map(MeterReading::getServiceConfigId).collect(Collectors.toSet());
        Map<UUID, ServiceConfig> servicesById = serviceConfigRepository.findAllById(svcIds)
                .stream()
                .collect(Collectors.toMap(ServiceConfig::getId, Function.identity()));

        Set<UUID> userIds = filtered.stream().map(MeterReading::getRecordedBy).collect(Collectors.toSet());
        Map<UUID, User> usersById = userRepository.findAllById(userIds)
                .stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));

        return filtered.stream()
                .map(r -> toResponse(
                        r,
                        roomsById.get(r.getRoomId()),
                        servicesById.get(r.getServiceConfigId()),
                        usersById.get(r.getRecordedBy())
                ))
                .toList();
    }

    private MeterReadingResponse toResponse(
            MeterReading r,
            Room room,
            ServiceConfig svc,
            User recorder
    ) {
        String photoUrl = presignedUploadPort.generateGetUrl(
                minioProperties.getBuckets().getMeterPhotos(),
                r.getPhotoKey(),
                PRESIGN_TTL
        );
        return new MeterReadingResponse(
                r.getId(),
                r.getBuildingId(),
                r.getRoomId(),
                room != null ? room.getRoomNumber() : "—",
                r.getServiceConfigId(),
                svc != null ? svc.getName() : "—",
                svc != null ? svc.getServiceType() : null,
                svc != null ? svc.getUnitLabel() : "",
                r.getBillingMonth(),
                r.getPreviousIndex(),
                r.getCurrentIndex(),
                r.getUsageAmount(),
                r.getPhotoKey(),
                photoUrl,
                r.getRecordedBy(),
                recorder != null ? recorder.getFullName() : "—",
                r.getRecordedAt(),
                r.getNotes()
        );
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
