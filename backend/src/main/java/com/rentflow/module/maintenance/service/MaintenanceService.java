package com.rentflow.module.maintenance.service;

import com.rentflow.common.exception.BusinessException;
import com.rentflow.common.exception.ErrorCode;
import com.rentflow.module.auth.domain.User;
import com.rentflow.module.auth.repository.UserRepository;
import com.rentflow.module.building.domain.Building;
import com.rentflow.module.building.domain.Room;
import com.rentflow.module.building.repository.BuildingRepository;
import com.rentflow.module.building.repository.RoomRepository;
import com.rentflow.module.building.service.BuildingAccessService;
import com.rentflow.module.contract.domain.Contract;
import com.rentflow.module.contract.domain.ContractStatus;
import com.rentflow.module.contract.repository.ContractRepository;
import com.rentflow.module.maintenance.domain.MaintenancePriority;
import com.rentflow.module.maintenance.domain.MaintenanceStatus;
import com.rentflow.module.maintenance.domain.MaintenanceTicket;
import com.rentflow.module.maintenance.dto.CreateMaintenanceTicketRequest;
import com.rentflow.module.maintenance.dto.MaintenanceTicketResponse;
import com.rentflow.module.maintenance.dto.UpdateMaintenanceTicketRequest;
import com.rentflow.module.maintenance.repository.MaintenanceTicketRepository;
import com.rentflow.module.notification.domain.InAppNotification;
import com.rentflow.module.notification.domain.NotificationType;
import com.rentflow.module.notification.repository.InAppNotificationRepository;
import com.rentflow.security.UserPrincipal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.List;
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
public class MaintenanceService {

    private final MaintenanceTicketRepository ticketRepository;
    private final ContractRepository contractRepository;
    private final BuildingRepository buildingRepository;
    private final RoomRepository roomRepository;
    private final UserRepository userRepository;
    private final BuildingAccessService buildingAccessService;
    private final InAppNotificationRepository notificationRepository;

    @Transactional
    public MaintenanceTicketResponse createTenantTicket(
            CreateMaintenanceTicketRequest request,
            UserPrincipal principal
    ) {
        List<Contract> tenantContracts = contractRepository.findByTenantUserIdOrderByCreatedAtDesc(principal.getId());
        Contract contract = tenantContracts.stream()
                .filter(c -> request.contractId() == null || c.getId().equals(request.contractId()))
                .filter(c -> c.getStatus() == ContractStatus.ACTIVE)
                .findFirst()
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.INVALID_REQUEST,
                        "Bạn cần có hợp đồng đang hiệu lực để gửi yêu cầu sửa chữa"
                ));

        MaintenanceTicket ticket = MaintenanceTicket.builder()
                .buildingId(contract.getBuildingId())
                .roomId(contract.getRoomId())
                .contractId(contract.getId())
                .reportedBy(principal.getId())
                .title(request.title().trim())
                .description(request.description().trim())
                .category(request.category())
                .priority(request.priority() != null ? request.priority() : MaintenancePriority.MEDIUM)
                .status(MaintenanceStatus.OPEN)
                .build();

        MaintenanceTicket saved = ticketRepository.save(ticket);
        return enrichSingle(saved);
    }

    @Transactional(readOnly = true)
    public List<MaintenanceTicketResponse> listTenantTickets(UserPrincipal principal) {
        List<MaintenanceTicket> tickets = ticketRepository.findByReportedByOrderByCreatedAtDesc(principal.getId());
        return enrichList(tickets);
    }

    @Transactional(readOnly = true)
    public List<MaintenanceTicketResponse> listManageTickets(
            UUID buildingId,
            MaintenanceStatus status,
            MaintenancePriority priority,
            UserPrincipal principal
    ) {
        List<Building> buildings = buildingId != null
                ? List.of(buildingAccessService.requireBuildingAccess(buildingId, principal))
                : buildingAccessService.listAccessibleBuildings(principal);
        if (buildings.isEmpty()) {
            return List.of();
        }
        Set<UUID> buildingIds = buildings.stream().map(Building::getId).collect(Collectors.toSet());
        List<MaintenanceTicket> tickets = buildingId != null
                ? ticketRepository.findByBuildingIdOrderByCreatedAtDesc(buildingId)
                : ticketRepository.findByBuildingIdInOrderByCreatedAtDesc(buildingIds);

        List<MaintenanceTicket> filtered = tickets.stream()
                .filter(t -> status == null || t.getStatus() == status)
                .filter(t -> priority == null || t.getPriority() == priority)
                .toList();
        return enrichList(filtered);
    }

    @Transactional
    public MaintenanceTicketResponse updateManageTicket(
            UUID ticketId,
            UpdateMaintenanceTicketRequest request,
            UserPrincipal principal
    ) {
        MaintenanceTicket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy yêu cầu sửa chữa"));
        buildingAccessService.requireBuildingAccess(ticket.getBuildingId(), principal);

        ticket.setStatus(request.status());
        if (request.priority() != null) {
            ticket.setPriority(request.priority());
        }
        if (request.resolutionNotes() != null) {
            ticket.setResolutionNotes(request.resolutionNotes().isBlank() ? null : request.resolutionNotes().trim());
        }
        if (request.estimatedCost() != null) {
            ticket.setEstimatedCost(request.estimatedCost().setScale(2, RoundingMode.HALF_UP));
        }
        if (request.actualCost() != null) {
            ticket.setActualCost(request.actualCost().setScale(2, RoundingMode.HALF_UP));
        }
        if (request.status() == MaintenanceStatus.RESOLVED || request.status() == MaintenanceStatus.CLOSED) {
            if (ticket.getResolvedAt() == null) {
                ticket.setResolvedAt(OffsetDateTime.now());
            }
        }
        ticket.setAssignedTo(principal.getId());

        MaintenanceTicket saved = ticketRepository.save(ticket);

        notificationRepository.save(InAppNotification.builder()
                .userId(ticket.getReportedBy())
                .type(NotificationType.MAINTENANCE_UPDATED)
                .title("Cập nhật yêu cầu sửa chữa: " + ticket.getTitle())
                .content("Trạng thái mới: " + ticket.getStatus().name()
                        + (ticket.getResolutionNotes() != null ? " — " + ticket.getResolutionNotes() : ""))
                .referenceType("MAINTENANCE")
                .referenceId(ticket.getId())
                .build());

        return enrichSingle(saved);
    }

    private MaintenanceTicketResponse enrichSingle(MaintenanceTicket t) {
        Building b = buildingRepository.findById(t.getBuildingId()).orElse(null);
        Room r = roomRepository.findById(t.getRoomId()).orElse(null);
        User reporter = userRepository.findById(t.getReportedBy()).orElse(null);
        return toResponse(t, b, r, reporter);
    }

    private List<MaintenanceTicketResponse> enrichList(List<MaintenanceTicket> tickets) {
        if (tickets.isEmpty()) {
            return List.of();
        }
        Set<UUID> buildingIds = tickets.stream().map(MaintenanceTicket::getBuildingId).collect(Collectors.toSet());
        Map<UUID, Building> buildingsById = buildingRepository.findAllById(buildingIds)
                .stream().collect(Collectors.toMap(Building::getId, Function.identity()));

        Set<UUID> roomIds = tickets.stream().map(MaintenanceTicket::getRoomId).collect(Collectors.toSet());
        Map<UUID, Room> roomsById = roomRepository.findAllById(roomIds)
                .stream().collect(Collectors.toMap(Room::getId, Function.identity()));

        Set<UUID> userIds = tickets.stream().map(MaintenanceTicket::getReportedBy).collect(Collectors.toSet());
        Map<UUID, User> usersById = userRepository.findAllById(userIds)
                .stream().collect(Collectors.toMap(User::getId, Function.identity()));

        return tickets.stream()
                .map(t -> toResponse(
                        t,
                        buildingsById.get(t.getBuildingId()),
                        roomsById.get(t.getRoomId()),
                        usersById.get(t.getReportedBy())
                ))
                .toList();
    }

    private MaintenanceTicketResponse toResponse(MaintenanceTicket t, Building b, Room r, User reporter) {
        return new MaintenanceTicketResponse(
                t.getId(),
                t.getBuildingId(),
                b != null ? b.getName() : "—",
                t.getRoomId(),
                r != null ? r.getRoomNumber() : "—",
                t.getContractId(),
                t.getReportedBy(),
                reporter != null ? reporter.getFullName() : "—",
                reporter != null ? reporter.getPhone() : "—",
                t.getTitle(),
                t.getDescription(),
                t.getCategory(),
                t.getPriority(),
                t.getStatus(),
                t.getPhotos() != null ? t.getPhotos() : List.of(),
                t.getResolutionNotes(),
                t.getResolvedAt(),
                t.getEstimatedCost(),
                t.getActualCost(),
                t.getCreatedAt(),
                t.getUpdatedAt()
        );
    }
}
