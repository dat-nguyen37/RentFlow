package com.rentflow.module.building.service;

import com.rentflow.common.exception.BusinessException;
import com.rentflow.common.exception.ErrorCode;
import com.rentflow.module.auth.domain.UserRole;
import com.rentflow.module.building.domain.Building;
import com.rentflow.module.building.domain.BuildingStaff;
import com.rentflow.module.building.repository.BuildingRepository;
import com.rentflow.module.building.repository.BuildingStaffRepository;
import com.rentflow.security.UserPrincipal;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BuildingAccessService {

    private final BuildingRepository buildingRepository;
    private final BuildingStaffRepository buildingStaffRepository;

    @Transactional(readOnly = true)
    public Building requireBuildingAccess(UUID buildingId, UserPrincipal principal) {
        Building building = buildingRepository.findById(buildingId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy khu trọ"));

        if (principal.getRole() == UserRole.OWNER && building.getOwnerId().equals(principal.getId())) {
            return building;
        }
        if (principal.getRole() == UserRole.MANAGER
                && buildingStaffRepository.existsByBuildingIdAndUserId(buildingId, principal.getId())) {
            return building;
        }
        throw new BusinessException(ErrorCode.FORBIDDEN, "Bạn không có quyền truy cập khu trọ này");
    }

    @Transactional(readOnly = true)
    public Building requireBuildingOwnership(UUID buildingId, UserPrincipal principal) {
        Building building = buildingRepository.findById(buildingId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy khu trọ"));

        if (principal.getRole() != UserRole.OWNER || !building.getOwnerId().equals(principal.getId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "Chỉ Chủ sở hữu khu trọ mới được thực hiện thao tác này");
        }
        return building;
    }

    @Transactional(readOnly = true)
    public List<Building> listAccessibleBuildings(UserPrincipal principal) {
        if (principal.getRole() == UserRole.OWNER) {
            return buildingRepository.findByOwnerIdOrderByCreatedAtDesc(principal.getId());
        }
        if (principal.getRole() == UserRole.MANAGER) {
            List<UUID> buildingIds = buildingStaffRepository.findByUserId(principal.getId())
                    .stream()
                    .map(BuildingStaff::getBuildingId)
                    .toList();
            if (buildingIds.isEmpty()) {
                return List.of();
            }
            return buildingRepository.findByIdInOrderByCreatedAtDesc(buildingIds);
        }
        throw new BusinessException(ErrorCode.FORBIDDEN);
    }
}
