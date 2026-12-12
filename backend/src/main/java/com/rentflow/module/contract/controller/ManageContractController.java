package com.rentflow.module.contract.controller;

import com.rentflow.common.dto.ApiResponse;
import com.rentflow.module.building.dto.PresignedPhotoUploadRequest;
import com.rentflow.module.building.dto.PresignedPhotoUploadResponse;
import com.rentflow.module.contract.domain.ContractStatus;
import com.rentflow.module.contract.dto.ContractMemberRequest;
import com.rentflow.module.contract.dto.ContractMemberResponse;
import com.rentflow.module.contract.dto.ContractResponse;
import com.rentflow.module.contract.dto.CreateContractRequest;
import com.rentflow.module.contract.dto.DocumentUrlResponse;
import com.rentflow.module.contract.dto.SignContractRequest;
import com.rentflow.module.contract.dto.TerminateContractRequest;
import com.rentflow.module.contract.dto.TerminationSettlementPreviewResponse;
import com.rentflow.module.contract.service.ContractLifecycleService;
import com.rentflow.module.contract.service.ContractMemberService;
import com.rentflow.module.contract.service.ContractTerminationService;
import com.rentflow.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/manage/contracts")
@RequiredArgsConstructor
@Tag(name = "Manage Contracts", description = "Lập hợp đồng điện tử, ký tay Canvas, quản lý thành viên & thanh lý hoàn cọc")
public class ManageContractController {

    private final ContractLifecycleService contractLifecycleService;
    private final ContractMemberService contractMemberService;
    private final ContractTerminationService contractTerminationService;

    @GetMapping
    @Operation(summary = "Danh sách hợp đồng theo khu trọ và trạng thái")
    public ResponseEntity<ApiResponse<List<ContractResponse>>> listContracts(
            @RequestParam(required = false) UUID buildingId,
            @RequestParam(required = false) ContractStatus status,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(contractLifecycleService.listManageContracts(buildingId, status, principal)));
    }

    @GetMapping("/{contractId}")
    @Operation(summary = "Xem chi tiết hợp đồng")
    public ResponseEntity<ApiResponse<ContractResponse>> getContract(
            @PathVariable UUID contractId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(contractLifecycleService.getManageContract(contractId, principal)));
    }

    @PostMapping
    @Operation(summary = "Lập hợp đồng mới từ phòng trống hoặc chuyển đổi từ đơn Đặt giữ chỗ")
    public ResponseEntity<ApiResponse<ContractResponse>> createContract(
            @Valid @RequestBody CreateContractRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        ContractResponse created = contractLifecycleService.createContract(request, principal);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Lập hợp đồng điện tử thành công"));
    }

    @PostMapping("/{contractId}/sign")
    @Operation(summary = "Ký tay điện tử trên hợp đồng (Chủ trọ hoặc ký trực tiếp cùng Khách thuê)")
    public ResponseEntity<ApiResponse<ContractResponse>> signContract(
            @PathVariable UUID contractId,
            @Valid @RequestBody SignContractRequest request,
            HttpServletRequest servletRequest,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        String clientIp = extractClientIp(servletRequest);
        ContractResponse signed = contractLifecycleService.signContractAsManage(contractId, request, clientIp, principal);
        String msg = signed.hasContractPdf()
                ? "Hai bên đã ký đủ — Đã xuất PDF hợp đồng và gửi email bản sao"
                : "Đã lưu chữ ký điện tử thành công";
        return ResponseEntity.ok(ApiResponse.ok(signed, msg));
    }

    @GetMapping("/{contractId}/pdf")
    @Operation(summary = "Lấy Presigned GET URL tải file PDF hợp đồng hoặc biên bản thanh lý")
    public ResponseEntity<ApiResponse<DocumentUrlResponse>> getDocumentUrl(
            @PathVariable UUID contractId,
            @RequestParam(defaultValue = "CONTRACT") String type,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                contractLifecycleService.getDocumentUrl(contractId, type, principal, false)
        ));
    }

    @GetMapping("/{contractId}/members")
    @Operation(summary = "Danh sách thành viên ở cùng trong hợp đồng")
    public ResponseEntity<ApiResponse<List<ContractMemberResponse>>> listMembers(
            @PathVariable UUID contractId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(contractMemberService.listMembers(contractId, principal)));
    }

    @PostMapping("/{contractId}/members")
    @Operation(summary = "Thêm thành viên ở cùng vào hợp đồng")
    public ResponseEntity<ApiResponse<ContractMemberResponse>> addMember(
            @PathVariable UUID contractId,
            @Valid @RequestBody ContractMemberRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        ContractMemberResponse created = contractMemberService.addMember(contractId, request, principal);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Thêm thành viên thành công"));
    }

    @PutMapping("/{contractId}/members/{memberId}")
    @Operation(summary = "Cập nhật thông tin thành viên & key ảnh CCCD")
    public ResponseEntity<ApiResponse<ContractMemberResponse>> updateMember(
            @PathVariable UUID contractId,
            @PathVariable UUID memberId,
            @Valid @RequestBody ContractMemberRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                contractMemberService.updateMember(contractId, memberId, request, principal),
                "Cập nhật thông tin thành viên thành công"
        ));
    }

    @DeleteMapping("/{contractId}/members/{memberId}")
    @Operation(summary = "Xóa thành viên khỏi hợp đồng")
    public ResponseEntity<ApiResponse<Void>> removeMember(
            @PathVariable UUID contractId,
            @PathVariable UUID memberId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        contractMemberService.removeMember(contractId, memberId, principal);
        return ResponseEntity.ok(ApiResponse.okMessage("Đã xóa thành viên khỏi hợp đồng"));
    }

    @PostMapping("/{contractId}/members/{memberId}/id-card/presign")
    @Operation(summary = "Cấp Presigned PUT URL để upload ảnh CCCD mặt trước/sau lên MinIO")
    public ResponseEntity<ApiResponse<PresignedPhotoUploadResponse>> presignIdCardUpload(
            @PathVariable UUID contractId,
            @PathVariable UUID memberId,
            @RequestParam(defaultValue = "front") String side,
            @Valid @RequestBody PresignedPhotoUploadRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                contractMemberService.createIdCardPresignedUpload(contractId, memberId, side, request, principal)
        ));
    }

    @PostMapping("/{contractId}/termination-preview")
    @Operation(summary = "Xem trước bảng quyết toán hoàn cọc thanh lý hợp đồng")
    public ResponseEntity<ApiResponse<TerminationSettlementPreviewResponse>> previewTermination(
            @PathVariable UUID contractId,
            @Valid @RequestBody TerminateContractRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                contractTerminationService.previewSettlement(contractId, request, principal)
        ));
    }

    @PostMapping("/{contractId}/terminate")
    @Operation(summary = "Thực hiện thanh lý hợp đồng, đối chiếu tài sản, hoàn cọc và xuất biên bản PDF")
    public ResponseEntity<ApiResponse<ContractResponse>> terminateContract(
            @PathVariable UUID contractId,
            @Valid @RequestBody TerminateContractRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        ContractResponse terminated = contractTerminationService.terminateContract(contractId, request, principal);
        return ResponseEntity.ok(ApiResponse.ok(
                terminated,
                "Đã thanh lý hợp đồng, giải phóng phòng và xuất biên bản thanh lý PDF"
        ));
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
