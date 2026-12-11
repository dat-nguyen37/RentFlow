package com.rentflow.module.building.service;

import com.rentflow.common.exception.BusinessException;
import com.rentflow.common.exception.ErrorCode;
import com.rentflow.module.auth.domain.User;
import com.rentflow.module.auth.domain.UserRole;
import com.rentflow.module.auth.domain.UserStatus;
import com.rentflow.module.auth.repository.UserRepository;
import com.rentflow.module.building.domain.BuildingStaff;
import com.rentflow.module.building.dto.AssignStaffRequest;
import com.rentflow.module.building.dto.BuildingStaffResponse;
import com.rentflow.module.building.repository.BuildingStaffRepository;
import com.rentflow.security.UserPrincipal;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BuildingStaffService {

    private final BuildingStaffRepository buildingStaffRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final BuildingAccessService buildingAccessService;

    @Transactional(readOnly = true)
    public List<BuildingStaffResponse> listStaff(UUID buildingId, UserPrincipal principal) {
        buildingAccessService.requireBuildingAccess(buildingId, principal);
        List<BuildingStaff> staffList = buildingStaffRepository.findByBuildingIdOrderByCreatedAtDesc(buildingId);
        if (staffList.isEmpty()) {
            return List.of();
        }
        List<UUID> userIds = staffList.stream().map(BuildingStaff::getUserId).toList();
        Map<UUID, User> usersById = userRepository.findAllById(userIds)
                .stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));

        return staffList.stream()
                .map(staff -> toResponse(staff, usersById.get(staff.getUserId())))
                .toList();
    }

    @Transactional
    public BuildingStaffResponse assignManager(UUID buildingId, AssignStaffRequest request, UserPrincipal principal) {
        buildingAccessService.requireBuildingOwnership(buildingId, principal);
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);

        User managerUser = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseGet(() -> createManagerAccount(normalizedEmail, request));

        if (managerUser.getRole() != UserRole.MANAGER) {
            throw new BusinessException(
                    ErrorCode.INVALID_REQUEST,
                    "Tài khoản này không thuộc vai trò Quản lý khu (MANAGER)"
            );
        }
        if (buildingStaffRepository.existsByBuildingIdAndUserId(buildingId, managerUser.getId())) {
            throw new BusinessException(ErrorCode.STAFF_ALREADY_ASSIGNED);
        }

        BuildingStaff staff = BuildingStaff.builder()
                .buildingId(buildingId)
                .userId(managerUser.getId())
                .role("MANAGER")
                .permissions(request.permissions() != null ? new HashMap<>(request.permissions()) : new HashMap<>())
                .assignedBy(principal.getId())
                .build();

        BuildingStaff saved = buildingStaffRepository.save(staff);
        return toResponse(saved, managerUser);
    }

    @Transactional
    public void removeStaff(UUID buildingId, UUID staffId, UserPrincipal principal) {
        buildingAccessService.requireBuildingOwnership(buildingId, principal);
        BuildingStaff staff = buildingStaffRepository.findById(staffId)
                .filter(s -> s.getBuildingId().equals(buildingId))
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy phân công quản lý"));
        buildingStaffRepository.delete(staff);
    }

    private User createManagerAccount(String normalizedEmail, AssignStaffRequest request) {
        if (request.fullName() == null || request.fullName().isBlank()
                || request.phone() == null || request.phone().isBlank()
                || request.password() == null || request.password().isBlank()) {
            throw new BusinessException(
                    ErrorCode.INVALID_REQUEST,
                    "Email chưa có trong hệ thống. Vui lòng nhập đầy đủ Họ tên, Số điện thoại và Mật khẩu để tạo tài khoản Quản lý mới"
            );
        }
        String normalizedPhone = request.phone().trim();
        if (userRepository.existsByPhone(normalizedPhone)) {
            throw new BusinessException(ErrorCode.PHONE_ALREADY_EXISTS);
        }

        User newManager = User.builder()
                .fullName(request.fullName().trim())
                .email(normalizedEmail)
                .phone(normalizedPhone)
                .passwordHash(passwordEncoder.encode(request.password()))
                .role(UserRole.MANAGER)
                .status(UserStatus.ACTIVE)
                .build();
        return userRepository.save(newManager);
    }

    private BuildingStaffResponse toResponse(BuildingStaff staff, User user) {
        return new BuildingStaffResponse(
                staff.getId(),
                staff.getBuildingId(),
                staff.getUserId(),
                user != null ? user.getFullName() : "—",
                user != null ? user.getEmail() : "—",
                user != null ? user.getPhone() : "—",
                staff.getRole(),
                staff.getPermissions(),
                staff.getCreatedAt()
        );
    }
}
