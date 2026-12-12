package com.rentflow.module.contract.controller;

import com.rentflow.common.dto.ApiResponse;
import com.rentflow.module.contract.dto.ContractResponse;
import com.rentflow.module.contract.dto.DocumentUrlResponse;
import com.rentflow.module.contract.dto.SignContractRequest;
import com.rentflow.module.contract.service.ContractLifecycleService;
import com.rentflow.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tenant/contracts")
@RequiredArgsConstructor
@Tag(name = "Tenant Contracts", description = "Khách thuê xem hợp đồng, ký điện tử và tải file PDF")
public class TenantContractController {

    private final ContractLifecycleService contractLifecycleService;

    @GetMapping
    @Operation(summary = "Danh sách hợp đồng thuê phòng của Khách thuê hiện tại")
    public ResponseEntity<ApiResponse<List<ContractResponse>>> listMyContracts(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(contractLifecycleService.listTenantContracts(principal)));
    }

    @GetMapping("/{contractId}")
    @Operation(summary = "Xem chi tiết hợp đồng của Khách thuê")
    public ResponseEntity<ApiResponse<ContractResponse>> getMyContract(
            @PathVariable UUID contractId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(contractLifecycleService.getTenantContract(contractId, principal)));
    }

    @PostMapping("/{contractId}/sign")
    @Operation(summary = "Khách thuê ký tay điện tử xác nhận hợp đồng")
    public ResponseEntity<ApiResponse<ContractResponse>> signAsTenant(
            @PathVariable UUID contractId,
            @Valid @RequestBody SignContractRequest request,
            HttpServletRequest servletRequest,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        String forwarded = servletRequest.getHeader("X-Forwarded-For");
        String clientIp = (forwarded != null && !forwarded.isBlank())
                ? forwarded.split(",")[0].trim()
                : servletRequest.getRemoteAddr();
        ContractResponse signed = contractLifecycleService.signContractAsTenant(contractId, request, clientIp, principal);
        String msg = signed.hasContractPdf()
                ? "Ký hợp đồng hoàn tất — Bản sao PDF đã được gửi về email của bạn"
                : "Đã lưu chữ ký của bạn, đang chờ Chủ trọ ký xác nhận";
        return ResponseEntity.ok(ApiResponse.ok(signed, msg));
    }

    @GetMapping("/{contractId}/pdf")
    @Operation(summary = "Lấy đường dẫn tải PDF hợp đồng hoặc biên bản thanh lý")
    public ResponseEntity<ApiResponse<DocumentUrlResponse>> getMyDocumentUrl(
            @PathVariable UUID contractId,
            @RequestParam(defaultValue = "CONTRACT") String type,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                contractLifecycleService.getDocumentUrl(contractId, type, principal, true)
        ));
    }
}
