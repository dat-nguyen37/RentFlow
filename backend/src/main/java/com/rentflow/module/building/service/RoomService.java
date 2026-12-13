package com.rentflow.module.building.service;

import com.rentflow.common.exception.BusinessException;
import com.rentflow.common.exception.ErrorCode;
import com.rentflow.infrastructure.cache.RedisCacheService;
import com.rentflow.module.building.domain.Room;
import com.rentflow.module.building.domain.RoomAsset;
import com.rentflow.module.building.domain.RoomStatus;
import com.rentflow.module.building.dto.RoomListingRequest;
import com.rentflow.module.building.dto.RoomPhotosUpdateRequest;
import com.rentflow.module.building.dto.RoomRequest;
import com.rentflow.module.building.dto.RoomResponse;
import com.rentflow.module.building.repository.RoomAssetRepository;
import com.rentflow.module.building.repository.RoomRepository;
import com.rentflow.security.UserPrincipal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RoomService {

    private final RoomRepository roomRepository;
    private final RoomAssetRepository roomAssetRepository;
    private final BuildingAccessService buildingAccessService;
    private final RedisCacheService redisCacheService;

    @Transactional(readOnly = true)
    public List<RoomResponse> listRooms(UUID buildingId, RoomStatus status, Integer floor, UserPrincipal principal) {
        buildingAccessService.requireBuildingAccess(buildingId, principal);
        List<Room> rooms = roomRepository.findByBuildingIdOrderByFloorAscRoomNumberAsc(buildingId);

        List<Room> filtered = rooms.stream()
                .filter(room -> status == null || room.getStatus() == status)
                .filter(room -> floor == null || room.getFloor().equals(floor))
                .toList();

        if (filtered.isEmpty()) {
            return List.of();
        }

        List<UUID> roomIds = filtered.stream().map(Room::getId).toList();
        Map<UUID, Long> assetCountByRoom = roomAssetRepository.findByRoomIdIn(roomIds)
                .stream()
                .collect(Collectors.groupingBy(RoomAsset::getRoomId, Collectors.counting()));

        return filtered.stream()
                .map(room -> toResponse(room, assetCountByRoom.getOrDefault(room.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public RoomResponse getRoom(UUID roomId, UserPrincipal principal) {
        Room room = requireRoomWithAccess(roomId, principal);
        long assetCount = roomAssetRepository.countByRoomId(roomId);
        return toResponse(room, assetCount);
    }

    @Transactional
    public RoomResponse createRoom(UUID buildingId, RoomRequest request, UserPrincipal principal) {
        buildingAccessService.requireBuildingAccess(buildingId, principal);
        String roomNumber = request.roomNumber().trim();

        if (roomRepository.existsByBuildingIdAndRoomNumberIgnoreCase(buildingId, roomNumber)) {
            throw new BusinessException(ErrorCode.ROOM_NUMBER_ALREADY_EXISTS);
        }

        Room room = Room.builder()
                .buildingId(buildingId)
                .roomNumber(roomNumber)
                .floor(request.floor())
                .areaSqm(request.areaSqm().setScale(2, RoundingMode.HALF_UP))
                .baseRent(request.baseRent().setScale(2, RoundingMode.HALF_UP))
                .defaultDeposit(request.defaultDeposit().setScale(2, RoundingMode.HALF_UP))
                .maxOccupants(request.maxOccupants())
                .status(request.status() != null ? request.status() : RoomStatus.AVAILABLE)
                .isListed(Boolean.TRUE.equals(request.isListed()))
                .listingTitle(trimToNull(request.listingTitle()))
                .description(trimToNull(request.description()))
                .amenities(normalizeStringList(request.amenities()))
                .photos(new ArrayList<>())
                .build();

        Room saved = roomRepository.save(room);
        return toResponse(saved, 0L);
    }

    @Transactional
    public RoomResponse updateRoom(UUID roomId, RoomRequest request, UserPrincipal principal) {
        Room room = requireRoomWithAccess(roomId, principal);
        String roomNumber = request.roomNumber().trim();

        if (roomRepository.existsByBuildingIdAndRoomNumberIgnoreCaseAndIdNot(
                room.getBuildingId(), roomNumber, roomId)) {
            throw new BusinessException(ErrorCode.ROOM_NUMBER_ALREADY_EXISTS);
        }

        room.setRoomNumber(roomNumber);
        room.setFloor(request.floor());
        room.setAreaSqm(request.areaSqm().setScale(2, RoundingMode.HALF_UP));
        room.setBaseRent(request.baseRent().setScale(2, RoundingMode.HALF_UP));
        room.setDefaultDeposit(request.defaultDeposit().setScale(2, RoundingMode.HALF_UP));
        room.setMaxOccupants(request.maxOccupants());
        if (request.status() != null && room.getStatus() != RoomStatus.OCCUPIED) {
            room.setStatus(request.status());
        }
        if (request.isListed() != null) {
            room.setIsListed(request.isListed());
        }
        room.setListingTitle(trimToNull(request.listingTitle()));
        room.setDescription(trimToNull(request.description()));
        if (request.amenities() != null) {
            room.setAmenities(normalizeStringList(request.amenities()));
        }

        Room saved = roomRepository.save(room);
        return toResponse(saved, roomAssetRepository.countByRoomId(roomId));
    }

    @Transactional
    public RoomResponse updateListing(UUID roomId, RoomListingRequest request, UserPrincipal principal) {
        Room room = requireRoomWithAccess(roomId, principal);
        if (Boolean.TRUE.equals(request.isListed()) && room.getStatus() == RoomStatus.OCCUPIED) {
            throw new BusinessException(
                    ErrorCode.INVALID_REQUEST,
                    "Không thể bật đăng tin công khai cho phòng đang có người thuê"
            );
        }

        room.setIsListed(request.isListed());
        if (request.listingTitle() != null) {
            room.setListingTitle(trimToNull(request.listingTitle()));
        }
        if (request.description() != null) {
            room.setDescription(trimToNull(request.description()));
        }

        Room saved = roomRepository.save(room);
        redisCacheService.evict(RedisCacheService.PUBLIC_FILTERS_KEY);
        return toResponse(saved, roomAssetRepository.countByRoomId(roomId));
    }

    @Transactional
    public RoomResponse updatePhotos(UUID roomId, RoomPhotosUpdateRequest request, UserPrincipal principal) {
        Room room = requireRoomWithAccess(roomId, principal);
        room.setPhotos(normalizeStringList(request.photos()));
        Room saved = roomRepository.save(room);
        return toResponse(saved, roomAssetRepository.countByRoomId(roomId));
    }

    @Transactional
    public void deleteRoom(UUID roomId, UserPrincipal principal) {
        Room room = requireRoomWithAccess(roomId, principal);
        if (room.getStatus() == RoomStatus.OCCUPIED || room.getStatus() == RoomStatus.HOLDING) {
            throw new BusinessException(
                    ErrorCode.INVALID_REQUEST,
                    "Không thể xóa phòng đang cho thuê hoặc đang có cọc giữ chỗ"
            );
        }
        roomRepository.delete(room);
    }

    @Transactional(readOnly = true)
    public Room requireRoomWithAccess(UUID roomId, UserPrincipal principal) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy phòng"));
        buildingAccessService.requireBuildingAccess(room.getBuildingId(), principal);
        return room;
    }

    private RoomResponse toResponse(Room room, long assetCount) {
        return new RoomResponse(
                room.getId(),
                room.getBuildingId(),
                room.getRoomNumber(),
                room.getFloor(),
                room.getAreaSqm(),
                room.getBaseRent(),
                room.getDefaultDeposit(),
                room.getMaxOccupants(),
                room.getStatus(),
                room.getIsListed(),
                room.getListingTitle(),
                room.getDescription(),
                room.getAmenities() != null ? room.getAmenities() : List.of(),
                room.getPhotos() != null ? room.getPhotos() : List.of(),
                assetCount,
                room.getVersion(),
                room.getCreatedAt(),
                room.getUpdatedAt()
        );
    }

    private List<String> normalizeStringList(List<String> items) {
        if (items == null) {
            return new ArrayList<>();
        }
        return items.stream()
                .filter(s -> s != null && !s.isBlank())
                .map(String::trim)
                .distinct()
                .collect(Collectors.toCollection(ArrayList::new));
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
