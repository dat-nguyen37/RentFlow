package com.rentflow.module.contract.service;

import com.rentflow.common.exception.BusinessException;
import com.rentflow.common.exception.ErrorCode;
import com.rentflow.common.port.DocumentStoragePort;
import com.rentflow.common.port.EmailNotificationPort;
import com.rentflow.common.port.PdfRenderPort;
import com.rentflow.common.port.PresignedUploadPort;
import com.rentflow.config.MinioProperties;
import com.rentflow.infrastructure.metrics.RentFlowMetrics;
import com.rentflow.module.auth.domain.User;
import com.rentflow.module.auth.domain.UserRole;
import com.rentflow.module.auth.domain.UserStatus;
import com.rentflow.module.auth.repository.UserRepository;
import com.rentflow.module.building.domain.Building;
import com.rentflow.module.building.domain.Room;
import com.rentflow.module.building.domain.RoomAsset;
import com.rentflow.module.building.domain.RoomStatus;
import com.rentflow.module.building.repository.BuildingRepository;
import com.rentflow.module.building.repository.RoomAssetRepository;
import com.rentflow.module.building.repository.RoomRepository;
import com.rentflow.module.building.service.BuildingAccessService;
import com.rentflow.module.contract.domain.Contract;
import com.rentflow.module.contract.domain.ContractMember;
import com.rentflow.module.contract.domain.ContractStatus;
import com.rentflow.module.contract.dto.ContractResponse;
import com.rentflow.module.contract.dto.CreateContractRequest;
import com.rentflow.module.contract.dto.DocumentUrlResponse;
import com.rentflow.module.contract.dto.SignContractRequest;
import com.rentflow.module.contract.repository.ContractMemberRepository;
import com.rentflow.module.contract.repository.ContractRepository;
import com.rentflow.module.marketplace.domain.BookingStatus;
import com.rentflow.module.marketplace.domain.BookingType;
import com.rentflow.module.marketplace.domain.RoomBooking;
import com.rentflow.module.marketplace.repository.RoomBookingRepository;
import com.rentflow.security.UserPrincipal;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ContractLifecycleService {

    private static final List<ContractStatus> OPEN_CONTRACT_STATUSES = List.of(
            ContractStatus.DRAFT,
            ContractStatus.PENDING_SIGNATURES,
            ContractStatus.ACTIVE
    );
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private static final DateTimeFormatter CODE_MONTH_FMT = DateTimeFormatter.ofPattern("yyyyMM");

    private final ContractRepository contractRepository;
    private final ContractMemberRepository contractMemberRepository;
    private final RoomRepository roomRepository;
    private final RoomAssetRepository roomAssetRepository;
    private final BuildingRepository buildingRepository;
    private final RoomBookingRepository roomBookingRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final BuildingAccessService buildingAccessService;
    private final DocumentStoragePort documentStoragePort;
    private final PresignedUploadPort presignedUploadPort;
    private final PdfRenderPort pdfRenderPort;
    private final EmailNotificationPort emailNotificationPort;
    private final MinioProperties minioProperties;
    private final RentFlowMetrics rentFlowMetrics;

    @Transactional
    public ContractResponse createContract(CreateContractRequest request, UserPrincipal principal) {
        if (!request.endDate().isAfter(request.startDate())) {
            throw new BusinessException(
                    ErrorCode.VALIDATION_ERROR,
                    "Ngày kết thúc hợp đồng phải sau ngày bắt đầu"
            );
        }

        Room room = roomRepository.findById(request.roomId())
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy phòng trọ"));
        Building building = buildingAccessService.requireBuildingAccess(room.getBuildingId(), principal);

        if (contractRepository.existsByRoomIdAndStatusIn(room.getId(), OPEN_CONTRACT_STATUSES)) {
            throw new BusinessException(
                    ErrorCode.CONCURRENCY_CONFLICT,
                    "Phòng này đang có hợp đồng hiệu lực hoặc đang chờ ký"
            );
        }

        BigDecimal holdDepositDeducted = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        UUID bookingId = null;

        if (request.bookingId() != null) {
            RoomBooking booking = roomBookingRepository.findById(request.bookingId())
                    .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy đơn đặt giữ chỗ"));
            if (!booking.getRoomId().equals(room.getId()) || booking.getBookingType() != BookingType.HOLD_DEPOSIT) {
                throw new BusinessException(
                        ErrorCode.INVALID_REQUEST,
                        "Đơn đặt phòng không thuộc phòng này hoặc không phải đơn cọc giữ chỗ"
                );
            }
            if (booking.getStatus() != BookingStatus.CONFIRMED && booking.getStatus() != BookingStatus.PENDING) {
                throw new BusinessException(
                        ErrorCode.BOOKING_INVALID_STATE,
                        "Đơn đặt giữ chỗ không ở trạng thái có thể chuyển đổi sang hợp đồng"
                );
            }
            holdDepositDeducted = booking.getHoldDepositPaid().compareTo(BigDecimal.ZERO) > 0
                    ? booking.getHoldDepositPaid().setScale(2, RoundingMode.HALF_UP)
                    : booking.getHoldDepositAmount().setScale(2, RoundingMode.HALF_UP);
            booking.setStatus(BookingStatus.CONVERTED_TO_CONTRACT);
            roomBookingRepository.save(booking);
            bookingId = booking.getId();
        } else if (room.getStatus() != RoomStatus.AVAILABLE) {
            throw new BusinessException(
                    ErrorCode.ROOM_NOT_AVAILABLE,
                    "Chỉ có thể lập hợp đồng trực tiếp cho phòng đang ở trạng thái Còn trống"
            );
        }

        BigDecimal monthlyRent = request.monthlyRent().setScale(2, RoundingMode.HALF_UP);
        BigDecimal depositAmount = request.depositAmount().setScale(2, RoundingMode.HALF_UP);
        BigDecimal remainingDue = depositAmount.subtract(holdDepositDeducted)
                .max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);

        User tenantUser = resolveOrCreateTenantUser(request);

        // Mark room HOLDING while awaiting both electronic signatures (Optimistic Locking @Version on Room).
        if (room.getStatus() == RoomStatus.AVAILABLE) {
            room.setStatus(RoomStatus.HOLDING);
            roomRepository.saveAndFlush(room);
        }

        Contract contract = Contract.builder()
                .contractCode(generateContractCode())
                .buildingId(building.getId())
                .roomId(room.getId())
                .bookingId(bookingId)
                .tenantUserId(tenantUser.getId())
                .landlordUserId(building.getOwnerId())
                .status(ContractStatus.PENDING_SIGNATURES)
                .startDate(request.startDate())
                .endDate(request.endDate())
                .monthlyRent(monthlyRent)
                .depositAmount(depositAmount)
                .holdDepositDeducted(holdDepositDeducted)
                .depositRemainingDue(remainingDue)
                .paymentDay(request.paymentDay())
                .termsNotes(trimToNull(request.termsNotes()))
                .build();

        Contract saved = contractRepository.save(contract);

        ContractMember primaryMember = ContractMember.builder()
                .contractId(saved.getId())
                .fullName(tenantUser.getFullName())
                .phone(tenantUser.getPhone())
                .identityNumber(trimToNull(request.tenantIdentityNumber()))
                .isPrimaryTenant(true)
                .moveInDate(request.startDate())
                .isActive(true)
                .build();
        contractMemberRepository.save(primaryMember);

        User landlord = userRepository.findById(building.getOwnerId()).orElse(null);
        return toResponse(saved, building, room, tenantUser, landlord, 1L);
    }

    @Transactional(readOnly = true)
    public List<ContractResponse> listManageContracts(
            UUID buildingId,
            ContractStatus status,
            UserPrincipal principal
    ) {
        List<Building> buildings = buildingId != null
                ? List.of(buildingAccessService.requireBuildingAccess(buildingId, principal))
                : buildingAccessService.listAccessibleBuildings(principal);
        if (buildings.isEmpty()) {
            return List.of();
        }
        Map<UUID, Building> buildingsById = buildings.stream()
                .collect(Collectors.toMap(Building::getId, Function.identity()));

        List<Contract> contracts = buildingId != null
                ? contractRepository.findByBuildingIdOrderByCreatedAtDesc(buildingId)
                : contractRepository.findByBuildingIdInOrderByCreatedAtDesc(buildingsById.keySet());

        List<Contract> filtered = contracts.stream()
                .filter(c -> status == null || c.getStatus() == status)
                .toList();

        return enrichContractList(filtered, buildingsById);
    }

    @Transactional(readOnly = true)
    public ContractResponse getManageContract(UUID contractId, UserPrincipal principal) {
        Contract contract = requireContractForManage(contractId, principal);
        return enrichSingleContract(contract);
    }

    @Transactional(readOnly = true)
    public List<ContractResponse> listTenantContracts(UserPrincipal principal) {
        List<Contract> contracts = contractRepository.findByTenantUserIdOrderByCreatedAtDesc(principal.getId());
        if (contracts.isEmpty()) {
            return List.of();
        }
        Set<UUID> buildingIds = contracts.stream().map(Contract::getBuildingId).collect(Collectors.toSet());
        Map<UUID, Building> buildingsById = buildingRepository.findAllById(buildingIds)
                .stream()
                .collect(Collectors.toMap(Building::getId, Function.identity()));
        return enrichContractList(contracts, buildingsById);
    }

    @Transactional(readOnly = true)
    public ContractResponse getTenantContract(UUID contractId, UserPrincipal principal) {
        Contract contract = contractRepository.findById(contractId)
                .filter(c -> c.getTenantUserId().equals(principal.getId()))
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy hợp đồng của bạn"));
        return enrichSingleContract(contract);
    }

    @Transactional
    public ContractResponse signContractAsManage(
            UUID contractId,
            SignContractRequest request,
            String clientIp,
            UserPrincipal principal
    ) {
        Contract contract = requireContractForManage(contractId, principal);
        boolean asTenant = "TENANT".equalsIgnoreCase(request.signerSide());
        return applySignature(contract, request.signatureBase64(), asTenant, clientIp);
    }

    @Transactional
    public ContractResponse signContractAsTenant(
            UUID contractId,
            SignContractRequest request,
            String clientIp,
            UserPrincipal principal
    ) {
        Contract contract = contractRepository.findById(contractId)
                .filter(c -> c.getTenantUserId().equals(principal.getId()))
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy hợp đồng của bạn"));
        return applySignature(contract, request.signatureBase64(), true, clientIp);
    }

    @Transactional(readOnly = true)
    public DocumentUrlResponse getDocumentUrl(
            UUID contractId,
            String docType,
            UserPrincipal principal,
            boolean isTenantRequest
    ) {
        Contract contract = isTenantRequest
                ? contractRepository.findById(contractId)
                        .filter(c -> c.getTenantUserId().equals(principal.getId()))
                        .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy hợp đồng"))
                : requireContractForManage(contractId, principal);

        String key;
        String fileName;
        if ("TERMINATION".equalsIgnoreCase(docType)) {
            key = contract.getTerminationPdfKey();
            fileName = contract.getContractCode() + "-bien-ban-thanh-ly.pdf";
        } else {
            key = contract.getContractPdfKey();
            fileName = contract.getContractCode() + "-hop-dong.pdf";
        }

        if (key == null || key.isBlank()) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Tài liệu PDF chưa được khởi tạo");
        }

        String url = presignedUploadPort.generateGetUrl(
                minioProperties.getBuckets().getDocumentsPdf(),
                key,
                Duration.ofMinutes(15)
        );
        return new DocumentUrlResponse(url, fileName);
    }

    public Contract requireContractForManage(UUID contractId, UserPrincipal principal) {
        Contract contract = contractRepository.findById(contractId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy hợp đồng"));
        buildingAccessService.requireBuildingAccess(contract.getBuildingId(), principal);
        return contract;
    }

    private ContractResponse applySignature(
            Contract contract,
            String signatureBase64,
            boolean isTenantSide,
            String clientIp
    ) {
        if (contract.getStatus() != ContractStatus.DRAFT && contract.getStatus() != ContractStatus.PENDING_SIGNATURES) {
            throw new BusinessException(
                    ErrorCode.CONTRACT_INVALID_STATE,
                    "Hợp đồng hiện không ở trạng thái chờ ký điện tử"
            );
        }

        byte[] signatureBytes = decodeBase64Png(signatureBase64);
        String bucket = minioProperties.getBuckets().getDocumentsPdf();
        String sideName = isTenantSide ? "tenant" : "landlord";
        String objectKey = String.format("contracts/%s/signatures/%s.png", contract.getId(), sideName);

        documentStoragePort.uploadBytes(bucket, objectKey, signatureBytes, "image/png");

        OffsetDateTime now = OffsetDateTime.now();
        String safeIp = clientIp != null && !clientIp.isBlank() ? clientIp.trim() : "unknown";

        if (isTenantSide) {
            contract.setTenantSignatureKey(objectKey);
            contract.setTenantSignedAt(now);
            contract.setTenantSignedIp(safeIp);
        } else {
            contract.setLandlordSignatureKey(objectKey);
            contract.setLandlordSignedAt(now);
            contract.setLandlordSignedIp(safeIp);
        }

        boolean bothSigned = contract.getLandlordSignatureKey() != null && contract.getTenantSignatureKey() != null;
        if (bothSigned) {
            activateAndGeneratePdf(contract);
        } else {
            contract.setStatus(ContractStatus.PENDING_SIGNATURES);
        }

        Contract saved = contractRepository.save(contract);
        return enrichSingleContract(saved);
    }

    private void activateAndGeneratePdf(Contract contract) {
        contract.setStatus(ContractStatus.ACTIVE);

        Room room = roomRepository.findById(contract.getRoomId())
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy phòng"));
        Building building = buildingRepository.findById(contract.getBuildingId())
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy khu trọ"));
        User landlord = userRepository.findById(contract.getLandlordUserId()).orElse(null);
        User tenant = userRepository.findById(contract.getTenantUserId()).orElse(null);

        room.setStatus(RoomStatus.OCCUPIED);
        room.setIsListed(false);
        roomRepository.saveAndFlush(room);

        String bucket = minioProperties.getBuckets().getDocumentsPdf();
        byte[] landlordSigBytes = safeDownload(bucket, contract.getLandlordSignatureKey());
        byte[] tenantSigBytes = safeDownload(bucket, contract.getTenantSignatureKey());

        List<Map<String, Object>> assetRows = roomAssetRepository.findByRoomIdOrderByCreatedAtAsc(room.getId())
                .stream()
                .map(asset -> {
                    Map<String, Object> row = new HashMap<>();
                    row.put("name", asset.getName());
                    row.put("quantity", asset.getQuantity());
                    row.put("condition", asset.getCondition().name());
                    row.put("compensationValue", asset.getCompensationValue());
                    return row;
                })
                .toList();

        Map<String, Object> vars = new HashMap<>();
        vars.put("contractCode", contract.getContractCode());
        vars.put("buildingName", building.getName());
        vars.put("buildingAddress", String.join(", ",
                List.of(building.getAddress(), building.getDistrict(), building.getCity())));
        vars.put("roomNumber", room.getRoomNumber());
        vars.put("areaSqm", room.getAreaSqm());
        vars.put("landlordName", landlord != null ? landlord.getFullName() : "Chủ trọ");
        vars.put("landlordPhone", landlord != null ? landlord.getPhone() : "-");
        vars.put("landlordEmail", landlord != null ? landlord.getEmail() : "-");
        vars.put("tenantName", tenant != null ? tenant.getFullName() : "Khách thuê");
        vars.put("tenantPhone", tenant != null ? tenant.getPhone() : "-");
        vars.put("tenantEmail", tenant != null ? tenant.getEmail() : "-");
        vars.put("startDate", contract.getStartDate().format(DATE_FMT));
        vars.put("endDate", contract.getEndDate().format(DATE_FMT));
        vars.put("monthlyRent", contract.getMonthlyRent());
        vars.put("paymentDay", contract.getPaymentDay());
        vars.put("depositAmount", contract.getDepositAmount());
        vars.put("holdDepositDeducted", contract.getHoldDepositDeducted());
        vars.put("depositRemainingDue", contract.getDepositRemainingDue());
        vars.put("termsNotes", contract.getTermsNotes());
        vars.put("assets", assetRows);
        vars.put("landlordSignatureBytes", landlordSigBytes);
        vars.put("landlordSignedAt", contract.getLandlordSignedAt() != null
                ? contract.getLandlordSignedAt().format(DATETIME_FMT) : "-");
        vars.put("landlordSignedIp", contract.getLandlordSignedIp());
        vars.put("tenantSignatureBytes", tenantSigBytes);
        vars.put("tenantSignedAt", contract.getTenantSignedAt() != null
                ? contract.getTenantSignedAt().format(DATETIME_FMT) : "-");
        vars.put("tenantSignedIp", contract.getTenantSignedIp());

        byte[] pdfBytes = pdfRenderPort.render("contract", vars);
        String pdfKey = String.format("contracts/%s/%s.pdf", contract.getId(), contract.getContractCode());
        documentStoragePort.uploadBytes(bucket, pdfKey, pdfBytes, "application/pdf");
        contract.setContractPdfKey(pdfKey);

        sendSignedContractEmails(contract, building, room, landlord, tenant, pdfBytes);
        rentFlowMetrics.recordContractActivated();
    }

    private void sendSignedContractEmails(
            Contract contract,
            Building building,
            Room room,
            User landlord,
            User tenant,
            byte[] pdfBytes
    ) {
        String subject = "[RentFlow] Bản sao Hợp đồng thuê phòng " + room.getRoomNumber() + " (" + contract.getContractCode() + ")";
        String html = "<p>Xin chào,</p>"
                + "<p>Hợp đồng điện tử <strong>" + contract.getContractCode() + "</strong> cho phòng <strong>"
                + room.getRoomNumber() + "</strong> tại <strong>" + building.getName()
                + "</strong> đã được cả hai bên ký xác nhận đầy đủ.</p>"
                + "<p>Vui lòng xem file PDF đính kèm có đầy đủ chữ ký điện tử và dấu vết thời gian/IP.</p>"
                + "<p>Trân trọng,<br/>RentFlow</p>";
        List<EmailNotificationPort.EmailAttachment> attachments = List.of(
                new EmailNotificationPort.EmailAttachment(
                        contract.getContractCode() + ".pdf",
                        pdfBytes,
                        "application/pdf"
                )
        );
        if (tenant != null && tenant.getEmail() != null) {
            emailNotificationPort.sendEmail(tenant.getEmail(), subject, html, attachments);
        }
        if (landlord != null && landlord.getEmail() != null) {
            emailNotificationPort.sendEmail(landlord.getEmail(), subject, html, attachments);
        }
    }

    private User resolveOrCreateTenantUser(CreateContractRequest request) {
        String normalizedEmail = request.tenantEmail().trim().toLowerCase(Locale.ROOT);
        String normalizedPhone = request.tenantPhone().trim();

        return userRepository.findByEmailIgnoreCase(normalizedEmail)
                .or(() -> userRepository.findByPhone(normalizedPhone))
                .orElseGet(() -> {
                    String rawPassword = request.tenantInitialPassword() != null
                            && !request.tenantInitialPassword().isBlank()
                            ? request.tenantInitialPassword()
                            : normalizedPhone;
                    User newTenant = User.builder()
                            .fullName(request.tenantFullName().trim())
                            .email(normalizedEmail)
                            .phone(normalizedPhone)
                            .identityNumber(trimToNull(request.tenantIdentityNumber()))
                            .passwordHash(passwordEncoder.encode(rawPassword))
                            .role(UserRole.TENANT)
                            .status(UserStatus.ACTIVE)
                            .build();
                    return userRepository.save(newTenant);
                });
    }

    private byte[] decodeBase64Png(String raw) {
        try {
            String cleaned = raw.contains(",") ? raw.substring(raw.indexOf(',') + 1) : raw;
            byte[] decoded = Base64.getDecoder().decode(cleaned.trim());
            if (decoded.length < 32) {
                throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Chữ ký không hợp lệ hoặc trống");
            }
            return decoded;
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Định dạng ảnh chữ ký Base64 không hợp lệ");
        }
    }

    private byte[] safeDownload(String bucket, String key) {
        if (key == null || key.isBlank()) {
            return null;
        }
        try {
            return documentStoragePort.downloadBytes(bucket, key);
        } catch (Exception ex) {
            log.warn("Unable to download signature {}: {}", key, ex.getMessage());
            return null;
        }
    }

    private String generateContractCode() {
        String prefix = "HD-" + OffsetDateTime.now().format(CODE_MONTH_FMT) + "-";
        for (int i = 0; i < 10; i++) {
            int rand = ThreadLocalRandom.current().nextInt(1000, 9999);
            String candidate = prefix + rand;
            if (!contractRepository.existsByContractCode(candidate)) {
                return candidate;
            }
        }
        return prefix + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);
    }

    public ContractResponse enrichSingleContract(Contract contract) {
        Building building = buildingRepository.findById(contract.getBuildingId()).orElse(null);
        Room room = roomRepository.findById(contract.getRoomId()).orElse(null);
        User tenant = userRepository.findById(contract.getTenantUserId()).orElse(null);
        User landlord = userRepository.findById(contract.getLandlordUserId()).orElse(null);
        long activeMembers = contractMemberRepository.countByContractIdAndIsActiveTrue(contract.getId());
        return toResponse(contract, building, room, tenant, landlord, activeMembers);
    }

    private List<ContractResponse> enrichContractList(List<Contract> contracts, Map<UUID, Building> buildingsById) {
        if (contracts.isEmpty()) {
            return List.of();
        }
        Set<UUID> roomIds = contracts.stream().map(Contract::getRoomId).collect(Collectors.toSet());
        Map<UUID, Room> roomsById = roomRepository.findAllById(roomIds)
                .stream()
                .collect(Collectors.toMap(Room::getId, Function.identity()));

        Set<UUID> userIds = contracts.stream()
                .flatMap(c -> java.util.stream.Stream.of(c.getTenantUserId(), c.getLandlordUserId()))
                .collect(Collectors.toSet());
        Map<UUID, User> usersById = userRepository.findAllById(userIds)
                .stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));

        Set<UUID> contractIds = contracts.stream().map(Contract::getId).collect(Collectors.toSet());
        Map<UUID, Long> activeMemberCounts = contractMemberRepository
                .countActiveMembersByContractIds(contractIds)
                .stream()
                .collect(Collectors.toMap(
                        ContractMemberRepository.ContractActiveMemberCount::getContractId,
                        ContractMemberRepository.ContractActiveMemberCount::getActiveCount
                ));

        return contracts.stream()
                .map(c -> toResponse(
                        c,
                        buildingsById.get(c.getBuildingId()),
                        roomsById.get(c.getRoomId()),
                        usersById.get(c.getTenantUserId()),
                        usersById.get(c.getLandlordUserId()),
                        activeMemberCounts.getOrDefault(c.getId(), 0L)
                ))
                .toList();
    }

    private ContractResponse toResponse(
            Contract c,
            Building b,
            Room r,
            User tenant,
            User landlord,
            long activeMembers
    ) {
        String fullAddress = b == null ? "—"
                : java.util.stream.Stream.of(b.getAddress(), b.getWard(), b.getDistrict(), b.getCity())
                        .filter(s -> s != null && !s.isBlank())
                        .collect(Collectors.joining(", "));
        return new ContractResponse(
                c.getId(),
                c.getContractCode(),
                c.getBuildingId(),
                b != null ? b.getName() : "—",
                b != null ? b.getCode() : "—",
                fullAddress,
                c.getRoomId(),
                r != null ? r.getRoomNumber() : "—",
                r != null ? r.getAreaSqm() : BigDecimal.ZERO,
                c.getBookingId(),
                c.getTenantUserId(),
                tenant != null ? tenant.getFullName() : "—",
                tenant != null ? tenant.getPhone() : "—",
                tenant != null ? tenant.getEmail() : "—",
                c.getLandlordUserId(),
                landlord != null ? landlord.getFullName() : "—",
                landlord != null ? landlord.getPhone() : "—",
                landlord != null ? landlord.getEmail() : "—",
                c.getStatus(),
                c.getStartDate(),
                c.getEndDate(),
                c.getMonthlyRent(),
                c.getDepositAmount(),
                c.getHoldDepositDeducted(),
                c.getDepositRemainingDue(),
                c.getPaymentDay(),
                c.getTermsNotes(),
                c.getLandlordSignatureKey() != null,
                c.getLandlordSignedAt(),
                c.getLandlordSignedIp(),
                c.getTenantSignatureKey() != null,
                c.getTenantSignedAt(),
                c.getTenantSignedIp(),
                c.getContractPdfKey() != null,
                c.getTerminatedAt(),
                c.getTerminationReason(),
                c.getAssetDamageDeduction(),
                c.getFinalUtilityDeduction(),
                c.getDepositRefundAmount(),
                c.getTerminationPdfKey() != null,
                activeMembers,
                c.getCreatedAt(),
                c.getUpdatedAt()
        );
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
