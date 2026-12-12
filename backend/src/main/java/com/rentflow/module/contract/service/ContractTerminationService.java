package com.rentflow.module.contract.service;

import com.rentflow.common.exception.BusinessException;
import com.rentflow.common.exception.ErrorCode;
import com.rentflow.common.port.DocumentStoragePort;
import com.rentflow.common.port.EmailNotificationPort;
import com.rentflow.common.port.PdfRenderPort;
import com.rentflow.config.MinioProperties;
import com.rentflow.module.auth.domain.User;
import com.rentflow.module.auth.repository.UserRepository;
import com.rentflow.module.building.domain.Building;
import com.rentflow.module.building.domain.Room;
import com.rentflow.module.building.domain.RoomAsset;
import com.rentflow.module.building.domain.RoomStatus;
import com.rentflow.module.building.repository.BuildingRepository;
import com.rentflow.module.building.repository.RoomAssetRepository;
import com.rentflow.module.building.repository.RoomRepository;
import com.rentflow.module.contract.domain.Contract;
import com.rentflow.module.contract.domain.ContractStatus;
import com.rentflow.module.contract.dto.ContractResponse;
import com.rentflow.module.contract.dto.TerminateContractRequest;
import com.rentflow.module.contract.dto.TerminationSettlementPreviewResponse;
import com.rentflow.module.contract.repository.ContractRepository;
import com.rentflow.security.UserPrincipal;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ContractTerminationService {

    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final ContractRepository contractRepository;
    private final ContractLifecycleService contractLifecycleService;
    private final RoomRepository roomRepository;
    private final RoomAssetRepository roomAssetRepository;
    private final BuildingRepository buildingRepository;
    private final UserRepository userRepository;
    private final PdfRenderPort pdfRenderPort;
    private final DocumentStoragePort documentStoragePort;
    private final EmailNotificationPort emailNotificationPort;
    private final MinioProperties minioProperties;

    @Transactional(readOnly = true)
    public TerminationSettlementPreviewResponse previewSettlement(
            UUID contractId,
            TerminateContractRequest request,
            UserPrincipal principal
    ) {
        Contract contract = contractLifecycleService.requireContractForManage(contractId, principal);
        return calculateSettlement(contract, request);
    }

    @Transactional
    public ContractResponse terminateContract(
            UUID contractId,
            TerminateContractRequest request,
            UserPrincipal principal
    ) {
        Contract contract = contractLifecycleService.requireContractForManage(contractId, principal);
        if (contract.getStatus() != ContractStatus.ACTIVE) {
            throw new BusinessException(
                    ErrorCode.CONTRACT_INVALID_STATE,
                    "Chỉ có thể thanh lý hợp đồng đang ở trạng thái Đang hiệu lực"
            );
        }

        TerminationSettlementPreviewResponse settlement = calculateSettlement(contract, request);

        // Apply reported asset condition updates
        if (request.assetDamages() != null && !request.assetDamages().isEmpty()) {
            List<RoomAsset> roomAssets = roomAssetRepository.findByRoomIdOrderByCreatedAtAsc(contract.getRoomId());
            Map<UUID, RoomAsset> assetsById = roomAssets.stream()
                    .collect(Collectors.toMap(RoomAsset::getId, Function.identity()));

            for (TerminateContractRequest.AssetDamageItem item : request.assetDamages()) {
                RoomAsset asset = assetsById.get(item.assetId());
                if (asset != null) {
                    asset.setCondition(item.newCondition());
                    if (item.note() != null && !item.note().isBlank()) {
                        asset.setNotes(item.note().trim());
                    }
                    roomAssetRepository.save(asset);
                }
            }
        }

        OffsetDateTime now = OffsetDateTime.now();
        contract.setStatus(ContractStatus.TERMINATED);
        contract.setTerminatedAt(now);
        contract.setTerminationReason(request.terminationReason().trim());
        contract.setFinalUtilityDeduction(settlement.finalUtilityDeduction());
        contract.setAssetDamageDeduction(settlement.assetDamageDeduction());
        contract.setDepositRefundAmount(settlement.depositRefundAmount());

        // Release room back to AVAILABLE
        Room room = roomRepository.findById(contract.getRoomId())
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy phòng"));
        room.setStatus(RoomStatus.AVAILABLE);
        roomRepository.saveAndFlush(room);

        Building building = buildingRepository.findById(contract.getBuildingId()).orElse(null);
        User landlord = userRepository.findById(contract.getLandlordUserId()).orElse(null);
        User tenant = userRepository.findById(contract.getTenantUserId()).orElse(null);

        // Render Termination Minute PDF & upload to MinIO
        Map<String, Object> vars = new HashMap<>();
        vars.put("contractCode", contract.getContractCode());
        vars.put("terminatedAt", now.format(DATETIME_FMT));
        vars.put("buildingName", building != null ? building.getName() : "-");
        vars.put("roomNumber", room.getRoomNumber());
        vars.put("landlordName", landlord != null ? landlord.getFullName() : "Chủ trọ");
        vars.put("tenantName", tenant != null ? tenant.getFullName() : "Khách thuê");
        vars.put("tenantPhone", tenant != null ? tenant.getPhone() : "-");
        vars.put("terminationReason", contract.getTerminationReason());
        vars.put("depositAmount", settlement.depositAmount());
        vars.put("finalUtilityDeduction", settlement.finalUtilityDeduction());
        vars.put("assetDamageDeduction", settlement.assetDamageDeduction());
        vars.put("depositRefundAmount", settlement.depositRefundAmount());
        vars.put("breakdownLines", settlement.breakdownLines());

        byte[] pdfBytes = pdfRenderPort.render("termination", vars);
        String bucket = minioProperties.getBuckets().getDocumentsPdf();
        String pdfKey = String.format("contracts/%s/%s-termination.pdf", contract.getId(), contract.getContractCode());
        documentStoragePort.uploadBytes(bucket, pdfKey, pdfBytes, "application/pdf");
        contract.setTerminationPdfKey(pdfKey);

        Contract saved = contractRepository.save(contract);
        sendTerminationEmails(saved, building, room, landlord, tenant, pdfBytes);

        return contractLifecycleService.enrichSingleContract(saved);
    }

    private TerminationSettlementPreviewResponse calculateSettlement(
            Contract contract,
            TerminateContractRequest request
    ) {
        BigDecimal depositAmount = contract.getDepositAmount().setScale(2, RoundingMode.HALF_UP);
        BigDecimal utilityTotal = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal assetDamageTotal = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        List<String> breakdown = new ArrayList<>();

        if (request.utilityItems() != null) {
            for (TerminateContractRequest.FinalUtilityItem item : request.utilityItems()) {
                if (item.finalIndex().compareTo(item.previousIndex()) < 0) {
                    throw new BusinessException(
                            ErrorCode.VALIDATION_ERROR,
                            "Chỉ số chốt cuối của " + item.name() + " không được nhỏ hơn chỉ số cũ"
                    );
                }
                BigDecimal usage = item.finalIndex().subtract(item.previousIndex()).setScale(2, RoundingMode.HALF_UP);
                BigDecimal cost = usage.multiply(item.unitPrice()).setScale(2, RoundingMode.HALF_UP);
                utilityTotal = utilityTotal.add(cost);
                String unit = item.unitLabel() != null && !item.unitLabel().isBlank() ? item.unitLabel() : "đơn vị";
                breakdown.add(String.format(
                        "%s: (%s - %s) = %s %s x %s = %s VND",
                        item.name(),
                        item.finalIndex().stripTrailingZeros().toPlainString(),
                        item.previousIndex().stripTrailingZeros().toPlainString(),
                        usage.stripTrailingZeros().toPlainString(),
                        unit,
                        item.unitPrice().setScale(0, RoundingMode.HALF_UP),
                        cost.setScale(0, RoundingMode.HALF_UP)
                ));
            }
        }

        if (request.assetDamages() != null && !request.assetDamages().isEmpty()) {
            Map<UUID, RoomAsset> assetsById = roomAssetRepository
                    .findByRoomIdOrderByCreatedAtAsc(contract.getRoomId())
                    .stream()
                    .collect(Collectors.toMap(RoomAsset::getId, Function.identity()));

            for (TerminateContractRequest.AssetDamageItem item : request.assetDamages()) {
                BigDecimal deduction = item.deductionAmount().setScale(2, RoundingMode.HALF_UP);
                if (deduction.compareTo(BigDecimal.ZERO) > 0) {
                    assetDamageTotal = assetDamageTotal.add(deduction);
                    RoomAsset asset = assetsById.get(item.assetId());
                    String assetName = asset != null ? asset.getName() : "Tài sản phòng";
                    breakdown.add(String.format(
                            "Khấu trừ tài sản [%s] (%s): %s VND%s",
                            assetName,
                            item.newCondition().name(),
                            deduction.setScale(0, RoundingMode.HALF_UP),
                            item.note() != null && !item.note().isBlank() ? " - " + item.note().trim() : ""
                    ));
                }
            }
        }

        BigDecimal refund = depositAmount
                .subtract(utilityTotal)
                .subtract(assetDamageTotal)
                .setScale(2, RoundingMode.HALF_UP);

        return new TerminationSettlementPreviewResponse(
                depositAmount,
                utilityTotal,
                assetDamageTotal,
                refund,
                breakdown
        );
    }

    private void sendTerminationEmails(
            Contract contract,
            Building building,
            Room room,
            User landlord,
            User tenant,
            byte[] pdfBytes
    ) {
        String subject = "[RentFlow] Biên bản Thanh lý hợp đồng " + contract.getContractCode() + " - Phòng " + room.getRoomNumber();
        String html = "<p>Xin chào,</p>"
                + "<p>Hợp đồng <strong>" + contract.getContractCode() + "</strong> (Phòng "
                + room.getRoomNumber() + " - " + (building != null ? building.getName() : "")
                + ") đã được thanh lý hoàn tất.</p>"
                + "<p>Vui lòng xem file PDF Biên bản thanh lý và quyết toán hoàn cọc đính kèm.</p>"
                + "<p>Trân trọng,<br/>RentFlow</p>";
        List<EmailNotificationPort.EmailAttachment> attachments = List.of(
                new EmailNotificationPort.EmailAttachment(
                        contract.getContractCode() + "-thanh-ly.pdf",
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
}
