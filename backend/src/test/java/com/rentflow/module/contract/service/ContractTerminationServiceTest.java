package com.rentflow.module.contract.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.rentflow.common.exception.BusinessException;
import com.rentflow.common.exception.ErrorCode;
import com.rentflow.common.port.DocumentStoragePort;
import com.rentflow.common.port.EmailNotificationPort;
import com.rentflow.common.port.PdfRenderPort;
import com.rentflow.config.MinioProperties;
import com.rentflow.module.auth.domain.User;
import com.rentflow.module.auth.domain.UserRole;
import com.rentflow.module.auth.repository.UserRepository;
import com.rentflow.module.building.domain.AssetCondition;
import com.rentflow.module.building.domain.Building;
import com.rentflow.module.building.domain.Room;
import com.rentflow.module.building.domain.RoomAsset;
import com.rentflow.module.building.domain.RoomStatus;
import com.rentflow.module.building.repository.BuildingRepository;
import com.rentflow.module.building.repository.RoomAssetRepository;
import com.rentflow.module.building.repository.RoomRepository;
import com.rentflow.module.contract.domain.Contract;
import com.rentflow.module.contract.domain.ContractStatus;
import com.rentflow.module.contract.dto.TerminateContractRequest;
import com.rentflow.module.contract.dto.TerminationSettlementPreviewResponse;
import com.rentflow.module.contract.repository.ContractRepository;
import com.rentflow.security.UserPrincipal;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ContractTerminationServiceTest {

    @Mock
    private ContractRepository contractRepository;
    @Mock
    private ContractLifecycleService contractLifecycleService;
    @Mock
    private RoomRepository roomRepository;
    @Mock
    private RoomAssetRepository roomAssetRepository;
    @Mock
    private BuildingRepository buildingRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private PdfRenderPort pdfRenderPort;
    @Mock
    private DocumentStoragePort documentStoragePort;
    @Mock
    private EmailNotificationPort emailNotificationPort;

    private MinioProperties minioProperties;
    private ContractTerminationService terminationService;

    private UUID contractId;
    private UUID roomId;
    private UUID buildingId;
    private UUID assetId;
    private Contract contract;
    private Room room;
    private RoomAsset asset;
    private UserPrincipal principal;

    @BeforeEach
    void setUp() {
        minioProperties = new MinioProperties();
        terminationService = new ContractTerminationService(
                contractRepository,
                contractLifecycleService,
                roomRepository,
                roomAssetRepository,
                buildingRepository,
                userRepository,
                pdfRenderPort,
                documentStoragePort,
                emailNotificationPort,
                minioProperties
        );

        contractId = UUID.randomUUID();
        roomId = UUID.randomUUID();
        buildingId = UUID.randomUUID();
        assetId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        UUID tenantId = UUID.randomUUID();

        contract = Contract.builder()
                .contractCode("HD-202612-1001")
                .buildingId(buildingId)
                .roomId(roomId)
                .landlordUserId(ownerId)
                .tenantUserId(tenantId)
                .status(ContractStatus.ACTIVE)
                .depositAmount(new BigDecimal("4000000.00"))
                .build();
        contract.setId(contractId);

        room = Room.builder().buildingId(buildingId).roomNumber("P.202").status(RoomStatus.OCCUPIED).build();
        room.setId(roomId);

        asset = RoomAsset.builder()
                .roomId(roomId)
                .name("Remote máy lạnh")
                .condition(AssetCondition.GOOD)
                .compensationValue(new BigDecimal("250000.00"))
                .build();
        asset.setId(assetId);

        User owner = User.builder()
                .email("owner@test.vn")
                .passwordHash("pass")
                .role(UserRole.OWNER)
                .status(com.rentflow.module.auth.domain.UserStatus.ACTIVE)
                .build();
        owner.setId(ownerId);
        principal = UserPrincipal.from(owner);
    }

    @Test
    @DisplayName("previewSettlement calculates final utilities + asset damage deductions accurately")
    void previewSettlementComputesNetRefund() {
        when(contractLifecycleService.requireContractForManage(contractId, principal)).thenReturn(contract);
        when(roomAssetRepository.findByRoomIdOrderByCreatedAtAsc(roomId)).thenReturn(List.of(asset));

        TerminateContractRequest req = new TerminateContractRequest(
                "Hết hạn hợp đồng",
                List.of(new TerminateContractRequest.FinalUtilityItem(
                        "Điện", new BigDecimal("100"), new BigDecimal("150"), new BigDecimal("3800"), "kWh"
                )),
                List.of(new TerminateContractRequest.AssetDamageItem(
                        assetId, AssetCondition.MISSING, new BigDecimal("250000"), "Mất remote"
                ))
        );

        TerminationSettlementPreviewResponse preview = terminationService.previewSettlement(contractId, req, principal);

        // Utilities: 50 * 3800 = 190,000; Damage: 250,000; Refund = 4,000,000 - 190,000 - 250,000 = 3,560,000
        assertThat(preview.finalUtilityDeduction()).isEqualByComparingTo("190000.00");
        assertThat(preview.assetDamageDeduction()).isEqualByComparingTo("250000.00");
        assertThat(preview.depositRefundAmount()).isEqualByComparingTo("3560000.00");
    }

    @Test
    @DisplayName("previewSettlement rejects final utility index lower than previous index")
    void previewSettlementRejectsNegativeUsage() {
        when(contractLifecycleService.requireContractForManage(contractId, principal)).thenReturn(contract);

        TerminateContractRequest req = new TerminateContractRequest(
                "Trả phòng sớm",
                List.of(new TerminateContractRequest.FinalUtilityItem(
                        "Điện", new BigDecimal("200"), new BigDecimal("150"), new BigDecimal("3800"), "kWh"
                )),
                List.of()
        );

        assertThatThrownBy(() -> terminationService.previewSettlement(contractId, req, principal))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ErrorCode.VALIDATION_ERROR);
    }

    @Test
    @DisplayName("terminateContract releases room to AVAILABLE, generates PDF, and stores in MinIO")
    void terminateContractReleasesRoomAndUploadsPdf() {
        when(contractLifecycleService.requireContractForManage(contractId, principal)).thenReturn(contract);
        when(roomRepository.findById(roomId)).thenReturn(Optional.of(room));
        when(buildingRepository.findById(buildingId)).thenReturn(Optional.of(Building.builder().name("Khu A").build()));
        when(userRepository.findById(any())).thenReturn(Optional.of(User.builder().fullName("Test").email("t@test.vn").build()));
        when(pdfRenderPort.render(eq("termination"), any())).thenReturn(new byte[]{1, 2, 3, 4});
        when(contractRepository.save(any(Contract.class))).thenAnswer(inv -> inv.getArgument(0));

        TerminateContractRequest req = new TerminateContractRequest("Khách trả phòng", List.of(), List.of());

        terminationService.terminateContract(contractId, req, principal);

        assertThat(contract.getStatus()).isEqualTo(ContractStatus.TERMINATED);
        assertThat(contract.getDepositRefundAmount()).isEqualByComparingTo("4000000.00");
        assertThat(room.getStatus()).isEqualTo(RoomStatus.AVAILABLE);
        verify(documentStoragePort).uploadBytes(eq("documents-pdf"), any(), any(), eq("application/pdf"));
    }
}
