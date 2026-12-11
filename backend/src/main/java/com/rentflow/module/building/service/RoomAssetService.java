package com.rentflow.module.building.service;

import com.rentflow.common.exception.BusinessException;
import com.rentflow.common.exception.ErrorCode;
import com.rentflow.module.building.domain.RoomAsset;
import com.rentflow.module.building.dto.RoomAssetRequest;
import com.rentflow.module.building.dto.RoomAssetResponse;
import com.rentflow.module.building.mapper.BuildingMapper;
import com.rentflow.module.building.repository.RoomAssetRepository;
import com.rentflow.security.UserPrincipal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RoomAssetService {

    private final RoomAssetRepository roomAssetRepository;
    private final RoomService roomService;
    private final BuildingMapper buildingMapper;

    @Transactional(readOnly = true)
    public List<RoomAssetResponse> listAssets(UUID roomId, UserPrincipal principal) {
        roomService.requireRoomWithAccess(roomId, principal);
        return roomAssetRepository.findByRoomIdOrderByCreatedAtAsc(roomId)
                .stream()
                .map(buildingMapper::toRoomAssetResponse)
                .toList();
    }

    @Transactional
    public RoomAssetResponse createAsset(UUID roomId, RoomAssetRequest request, UserPrincipal principal) {
        roomService.requireRoomWithAccess(roomId, principal);
        RoomAsset asset = RoomAsset.builder()
                .roomId(roomId)
                .name(request.name().trim())
                .category(request.category().trim().toUpperCase(Locale.ROOT))
                .quantity(request.quantity())
                .condition(request.condition())
                .purchaseValue(request.purchaseValue().setScale(2, RoundingMode.HALF_UP))
                .compensationValue(request.compensationValue().setScale(2, RoundingMode.HALF_UP))
                .notes(request.notes() != null && !request.notes().isBlank() ? request.notes().trim() : null)
                .build();

        return buildingMapper.toRoomAssetResponse(roomAssetRepository.save(asset));
    }

    @Transactional
    public RoomAssetResponse updateAsset(UUID roomId, UUID assetId, RoomAssetRequest request, UserPrincipal principal) {
        roomService.requireRoomWithAccess(roomId, principal);
        RoomAsset asset = roomAssetRepository.findById(assetId)
                .filter(a -> a.getRoomId().equals(roomId))
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy tài sản phòng"));

        asset.setName(request.name().trim());
        asset.setCategory(request.category().trim().toUpperCase(Locale.ROOT));
        asset.setQuantity(request.quantity());
        asset.setCondition(request.condition());
        asset.setPurchaseValue(request.purchaseValue().setScale(2, RoundingMode.HALF_UP));
        asset.setCompensationValue(request.compensationValue().setScale(2, RoundingMode.HALF_UP));
        asset.setNotes(request.notes() != null && !request.notes().isBlank() ? request.notes().trim() : null);

        return buildingMapper.toRoomAssetResponse(roomAssetRepository.save(asset));
    }

    @Transactional
    public void deleteAsset(UUID roomId, UUID assetId, UserPrincipal principal) {
        roomService.requireRoomWithAccess(roomId, principal);
        RoomAsset asset = roomAssetRepository.findById(assetId)
                .filter(a -> a.getRoomId().equals(roomId))
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy tài sản phòng"));
        roomAssetRepository.delete(asset);
    }
}
