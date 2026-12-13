package com.rentflow.module.marketplace.service;

import com.rentflow.common.dto.PageResponse;
import com.rentflow.common.exception.BusinessException;
import com.rentflow.common.exception.ErrorCode;
import com.rentflow.infrastructure.cache.RedisCacheService;
import com.rentflow.module.building.domain.Building;
import com.rentflow.module.building.domain.Room;
import com.rentflow.module.building.domain.RoomStatus;
import com.rentflow.module.building.dto.RoomAssetResponse;
import com.rentflow.module.building.dto.ServiceConfigResponse;
import com.rentflow.module.building.mapper.BuildingMapper;
import com.rentflow.module.building.repository.BuildingRepository;
import com.rentflow.module.building.repository.RoomAssetRepository;
import com.rentflow.module.building.repository.RoomRepository;
import com.rentflow.module.building.repository.ServiceConfigRepository;
import com.rentflow.module.marketplace.dto.MarketplaceFiltersResponse;
import com.rentflow.module.marketplace.dto.PublicRoomDetailResponse;
import com.rentflow.module.marketplace.dto.PublicRoomSummaryResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PublicListingService {

    private static final BigDecimal DEFAULT_HOLD_DEPOSIT = new BigDecimal("500000.00");
    private static final List<RoomStatus> PUBLIC_VISIBLE_STATUSES = List.of(RoomStatus.AVAILABLE, RoomStatus.HOLDING);

    private final RoomRepository roomRepository;
    private final BuildingRepository buildingRepository;
    private final ServiceConfigRepository serviceConfigRepository;
    private final RoomAssetRepository roomAssetRepository;
    private final BuildingMapper buildingMapper;
    private final RedisCacheService redisCacheService;

    @Transactional(readOnly = true)
    public PageResponse<PublicRoomSummaryResponse> searchListings(
            String keyword,
            String city,
            String district,
            BigDecimal minRent,
            BigDecimal maxRent,
            BigDecimal minArea,
            List<String> amenities,
            int page,
            int size
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 48);

        List<Room> listedRooms = roomRepository.findByIsListedTrueAndStatusInOrderByUpdatedAtDesc(
                PUBLIC_VISIBLE_STATUSES
        );
        if (listedRooms.isEmpty()) {
            return emptyPage(safePage, safeSize);
        }

        Set<UUID> buildingIds = listedRooms.stream().map(Room::getBuildingId).collect(Collectors.toSet());
        Map<UUID, Building> activeBuildings = buildingRepository.findAllById(buildingIds)
                .stream()
                .filter(b -> Boolean.TRUE.equals(b.getIsActive()))
                .collect(Collectors.toMap(Building::getId, Function.identity()));

        String normalizedKeyword = normalizeLower(keyword);
        String normalizedCity = normalizeLower(city);
        String normalizedDistrict = normalizeLower(district);
        List<String> requiredAmenities = amenities == null
                ? List.of()
                : amenities.stream()
                        .filter(a -> a != null && !a.isBlank())
                        .map(a -> a.trim().toLowerCase(Locale.ROOT))
                        .toList();

        List<PublicRoomSummaryResponse> matched = listedRooms.stream()
                .filter(room -> activeBuildings.containsKey(room.getBuildingId()))
                .filter(room -> matchesFilters(
                        room,
                        activeBuildings.get(room.getBuildingId()),
                        normalizedKeyword,
                        normalizedCity,
                        normalizedDistrict,
                        minRent,
                        maxRent,
                        minArea,
                        requiredAmenities
                ))
                .sorted(Comparator
                        .comparing((Room r) -> r.getStatus() == RoomStatus.AVAILABLE ? 0 : 1)
                        .thenComparing(Room::getUpdatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(room -> toSummary(room, activeBuildings.get(room.getBuildingId())))
                .toList();

        int totalElements = matched.size();
        int totalPages = totalElements == 0 ? 0 : (int) Math.ceil((double) totalElements / safeSize);
        int fromIndex = Math.min(safePage * safeSize, totalElements);
        int toIndex = Math.min(fromIndex + safeSize, totalElements);
        List<PublicRoomSummaryResponse> slice = matched.subList(fromIndex, toIndex);

        return PageResponse.<PublicRoomSummaryResponse>builder()
                .items(slice)
                .page(safePage)
                .size(safeSize)
                .totalElements(totalElements)
                .totalPages(totalPages)
                .first(safePage == 0)
                .last(totalPages == 0 || safePage >= totalPages - 1)
                .build();
    }

    @Transactional(readOnly = true)
    public MarketplaceFiltersResponse getFilterOptions() {
        return redisCacheService.getOrCompute(
                RedisCacheService.PUBLIC_FILTERS_KEY,
                MarketplaceFiltersResponse.class,
                Duration.ofMinutes(5),
                this::computeFilterOptionsFromDb
        );
    }

    private MarketplaceFiltersResponse computeFilterOptionsFromDb() {
        List<Room> listedRooms = roomRepository.findByIsListedTrueAndStatusInOrderByUpdatedAtDesc(
                PUBLIC_VISIBLE_STATUSES
        );
        if (listedRooms.isEmpty()) {
            return new MarketplaceFiltersResponse(List.of(), Map.of());
        }

        Set<UUID> buildingIds = listedRooms.stream().map(Room::getBuildingId).collect(Collectors.toSet());
        List<Building> activeBuildings = buildingRepository.findAllById(buildingIds)
                .stream()
                .filter(b -> Boolean.TRUE.equals(b.getIsActive()))
                .toList();

        Map<String, Set<String>> districtsByCity = new TreeMap<>();
        for (Building b : activeBuildings) {
            if (b.getCity() != null && !b.getCity().isBlank()) {
                Set<String> districts = districtsByCity.computeIfAbsent(b.getCity().trim(), k -> new TreeSet<>());
                if (b.getDistrict() != null && !b.getDistrict().isBlank()) {
                    districts.add(b.getDistrict().trim());
                }
            }
        }

        Map<String, List<String>> sortedMap = new TreeMap<>();
        districtsByCity.forEach((k, v) -> sortedMap.put(k, List.copyOf(v)));

        return new MarketplaceFiltersResponse(List.copyOf(sortedMap.keySet()), sortedMap);
    }

    @Transactional(readOnly = true)
    public PublicRoomDetailResponse getListingDetail(UUID roomId) {
        Room room = roomRepository.findById(roomId)
                .filter(r -> Boolean.TRUE.equals(r.getIsListed()))
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy tin đăng phòng trọ"));

        Building building = buildingRepository.findById(room.getBuildingId())
                .filter(b -> Boolean.TRUE.equals(b.getIsActive()))
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Khu trọ hiện không hoạt động"));

        List<ServiceConfigResponse> services = serviceConfigRepository
                .findByBuildingIdOrderByServiceTypeAscCreatedAtAsc(building.getId())
                .stream()
                .filter(svc -> Boolean.TRUE.equals(svc.getIsActive()))
                .map(buildingMapper::toServiceConfigResponse)
                .toList();

        List<RoomAssetResponse> assets = roomAssetRepository.findByRoomIdOrderByCreatedAtAsc(room.getId())
                .stream()
                .map(buildingMapper::toRoomAssetResponse)
                .toList();

        return new PublicRoomDetailResponse(
                room.getId(),
                building.getId(),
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
                room.getRoomNumber(),
                room.getFloor(),
                room.getAreaSqm(),
                room.getBaseRent(),
                room.getDefaultDeposit(),
                resolveSuggestedHoldDeposit(room),
                room.getMaxOccupants(),
                room.getStatus(),
                room.getListingTitle(),
                room.getDescription(),
                room.getAmenities() != null ? room.getAmenities() : List.of(),
                room.getPhotos() != null ? room.getPhotos() : List.of(),
                services,
                assets,
                room.getUpdatedAt()
        );
    }

    public BigDecimal resolveSuggestedHoldDeposit(Room room) {
        if (room.getDefaultDeposit() != null && room.getDefaultDeposit().compareTo(BigDecimal.ZERO) > 0) {
            return room.getDefaultDeposit().min(DEFAULT_HOLD_DEPOSIT).setScale(2, RoundingMode.HALF_UP);
        }
        return DEFAULT_HOLD_DEPOSIT;
    }

    private boolean matchesFilters(
            Room room,
            Building building,
            String keyword,
            String city,
            String district,
            BigDecimal minRent,
            BigDecimal maxRent,
            BigDecimal minArea,
            List<String> requiredAmenities
    ) {
        if (city != null && (building.getCity() == null || !building.getCity().toLowerCase(Locale.ROOT).contains(city))) {
            return false;
        }
        if (district != null
                && (building.getDistrict() == null || !building.getDistrict().toLowerCase(Locale.ROOT).contains(district))) {
            return false;
        }
        if (minRent != null && room.getBaseRent().compareTo(minRent) < 0) {
            return false;
        }
        if (maxRent != null && room.getBaseRent().compareTo(maxRent) > 0) {
            return false;
        }
        if (minArea != null && room.getAreaSqm().compareTo(minArea) < 0) {
            return false;
        }
        if (keyword != null) {
            String haystack = String.join(
                    " ",
                    safe(room.getListingTitle()),
                    safe(room.getDescription()),
                    safe(room.getRoomNumber()),
                    safe(building.getName()),
                    safe(building.getAddress()),
                    safe(building.getWard()),
                    safe(building.getDistrict()),
                    safe(building.getCity())
            ).toLowerCase(Locale.ROOT);
            if (!haystack.contains(keyword)) {
                return false;
            }
        }
        if (!requiredAmenities.isEmpty()) {
            Set<String> roomAmenities = room.getAmenities() == null
                    ? Set.of()
                    : room.getAmenities().stream()
                            .filter(a -> a != null && !a.isBlank())
                            .map(a -> a.trim().toLowerCase(Locale.ROOT))
                            .collect(Collectors.toSet());
            for (String required : requiredAmenities) {
                if (!roomAmenities.contains(required)) {
                    return false;
                }
            }
        }
        return true;
    }

    private PublicRoomSummaryResponse toSummary(Room room, Building building) {
        return new PublicRoomSummaryResponse(
                room.getId(),
                building.getId(),
                building.getName(),
                building.getCode(),
                building.getAddress(),
                building.getWard(),
                building.getDistrict(),
                building.getCity(),
                room.getRoomNumber(),
                room.getFloor(),
                room.getAreaSqm(),
                room.getBaseRent(),
                room.getDefaultDeposit(),
                room.getMaxOccupants(),
                room.getStatus(),
                room.getListingTitle(),
                room.getDescription(),
                room.getAmenities() != null ? room.getAmenities() : List.of(),
                room.getPhotos() != null ? room.getPhotos() : List.of(),
                room.getUpdatedAt()
        );
    }

    private PageResponse<PublicRoomSummaryResponse> emptyPage(int page, int size) {
        return PageResponse.<PublicRoomSummaryResponse>builder()
                .items(List.of())
                .page(page)
                .size(size)
                .totalElements(0)
                .totalPages(0)
                .first(true)
                .last(true)
                .build();
    }

    private String normalizeLower(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim().toLowerCase(Locale.ROOT);
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
