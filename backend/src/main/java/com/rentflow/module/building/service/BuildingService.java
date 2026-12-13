package com.rentflow.module.building.service;

import com.rentflow.common.exception.BusinessException;
import com.rentflow.common.exception.ErrorCode;
import com.rentflow.infrastructure.cache.RedisCacheService;
import com.rentflow.module.building.domain.Building;
import com.rentflow.module.building.domain.Room;
import com.rentflow.module.building.domain.RoomStatus;
import com.rentflow.module.building.dto.BuildingRequest;
import com.rentflow.module.building.dto.BuildingResponse;
import com.rentflow.module.building.repository.BuildingRepository;
import com.rentflow.module.building.repository.RoomRepository;
import com.rentflow.security.UserPrincipal;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BuildingService {

    private final BuildingRepository buildingRepository;
    private final RoomRepository roomRepository;
    private final BuildingAccessService buildingAccessService;
    private final RedisCacheService redisCacheService;

    @Transactional(readOnly = true)
    public List<BuildingResponse> listBuildings(UserPrincipal principal) {
        List<Building> buildings = buildingAccessService.listAccessibleBuildings(principal);
        if (buildings.isEmpty()) {
            return List.of();
        }
        List<UUID> buildingIds = buildings.stream().map(Building::getId).toList();
        Map<UUID, List<Room>> roomsByBuilding = roomRepository.findByBuildingIdIn(buildingIds)
                .stream()
                .collect(Collectors.groupingBy(Room::getBuildingId));

        return buildings.stream()
                .map(building -> toResponse(building, roomsByBuilding.getOrDefault(building.getId(), List.of())))
                .toList();
    }

    @Transactional(readOnly = true)
    public BuildingResponse getBuilding(UUID buildingId, UserPrincipal principal) {
        Building building = buildingAccessService.requireBuildingAccess(buildingId, principal);
        List<Room> rooms = roomRepository.findByBuildingIdOrderByFloorAscRoomNumberAsc(buildingId);
        return toResponse(building, rooms);
    }

    @Transactional
    public BuildingResponse createBuilding(BuildingRequest request, UserPrincipal principal) {
        String normalizedCode = request.code().trim().toUpperCase(Locale.ROOT);
        if (buildingRepository.existsByOwnerIdAndCodeIgnoreCase(principal.getId(), normalizedCode)) {
            throw new BusinessException(ErrorCode.BUILDING_CODE_ALREADY_EXISTS);
        }

        Building building = Building.builder()
                .ownerId(principal.getId())
                .name(request.name().trim())
                .code(normalizedCode)
                .address(request.address().trim())
                .ward(trimToNull(request.ward()))
                .district(request.district().trim())
                .city(request.city().trim())
                .totalFloors(request.totalFloors())
                .description(trimToNull(request.description()))
                .bankCode(normalizeUpperOrNull(request.bankCode()))
                .bankAccountNumber(trimToNull(request.bankAccountNumber()))
                .bankAccountName(normalizeUpperOrNull(request.bankAccountName()))
                .billingDay(request.billingDay())
                .paymentDueDays(request.paymentDueDays())
                .isActive(true)
                .build();

        Building saved = buildingRepository.save(building);
        redisCacheService.evict(RedisCacheService.PUBLIC_FILTERS_KEY);
        return toResponse(saved, List.of());
    }

    @Transactional
    public BuildingResponse updateBuilding(UUID buildingId, BuildingRequest request, UserPrincipal principal) {
        Building building = buildingAccessService.requireBuildingOwnership(buildingId, principal);
        String normalizedCode = request.code().trim().toUpperCase(Locale.ROOT);

        if (buildingRepository.existsByOwnerIdAndCodeIgnoreCaseAndIdNot(principal.getId(), normalizedCode, buildingId)) {
            throw new BusinessException(ErrorCode.BUILDING_CODE_ALREADY_EXISTS);
        }

        building.setName(request.name().trim());
        building.setCode(normalizedCode);
        building.setAddress(request.address().trim());
        building.setWard(trimToNull(request.ward()));
        building.setDistrict(request.district().trim());
        building.setCity(request.city().trim());
        building.setTotalFloors(request.totalFloors());
        building.setDescription(trimToNull(request.description()));
        building.setBankCode(normalizeUpperOrNull(request.bankCode()));
        building.setBankAccountNumber(trimToNull(request.bankAccountNumber()));
        building.setBankAccountName(normalizeUpperOrNull(request.bankAccountName()));
        building.setBillingDay(request.billingDay());
        building.setPaymentDueDays(request.paymentDueDays());

        Building saved = buildingRepository.save(building);
        redisCacheService.evict(RedisCacheService.PUBLIC_FILTERS_KEY);
        List<Room> rooms = roomRepository.findByBuildingIdOrderByFloorAscRoomNumberAsc(buildingId);
        return toResponse(saved, rooms);
    }

    @Transactional
    public void deleteBuilding(UUID buildingId, UserPrincipal principal) {
        Building building = buildingAccessService.requireBuildingOwnership(buildingId, principal);
        long occupiedCount = roomRepository.countByBuildingIdAndStatus(buildingId, RoomStatus.OCCUPIED);
        if (occupiedCount > 0) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "Không thể xóa khu trọ đang có phòng cho thuê");
        }
        buildingRepository.delete(building);
        redisCacheService.evict(RedisCacheService.PUBLIC_FILTERS_KEY);
    }

    private BuildingResponse toResponse(Building building, List<Room> rooms) {
        long available = rooms.stream().filter(r -> r.getStatus() == RoomStatus.AVAILABLE).count();
        long occupied = rooms.stream().filter(r -> r.getStatus() == RoomStatus.OCCUPIED).count();
        long holding = rooms.stream().filter(r -> r.getStatus() == RoomStatus.HOLDING).count();
        long maintenance = rooms.stream().filter(r -> r.getStatus() == RoomStatus.MAINTENANCE).count();

        return new BuildingResponse(
                building.getId(),
                building.getOwnerId(),
                building.getName(),
                building.getCode(),
                building.getAddress(),
                building.getWard(),
                building.getDistrict(),
                building.getCity(),
                building.getTotalFloors(),
                building.getDescription(),
                building.getBankCode(),
                building.getBankAccountNumber(),
                building.getBankAccountName(),
                building.getBillingDay(),
                building.getPaymentDueDays(),
                building.getIsActive(),
                rooms.size(),
                available,
                occupied,
                holding,
                maintenance,
                building.getCreatedAt(),
                building.getUpdatedAt()
        );
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private String normalizeUpperOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim().toUpperCase(Locale.ROOT);
    }
}
