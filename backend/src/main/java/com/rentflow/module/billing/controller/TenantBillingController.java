package com.rentflow.module.billing.controller;

import com.rentflow.common.dto.ApiResponse;
import com.rentflow.module.billing.dto.InvoiceResponse;
import com.rentflow.module.billing.dto.MeterReadingResponse;
import com.rentflow.module.billing.service.TenantBillingService;
import com.rentflow.module.contract.dto.DocumentUrlResponse;
import com.rentflow.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tenant")
@RequiredArgsConstructor
@Tag(name = "Tenant Billing", description = "Khách thuê xem hóa đơn, ảnh chụp công tơ và quét mã VietQR")
public class TenantBillingController {

    private final TenantBillingService tenantBillingService;

    @GetMapping("/invoices")
    @Operation(summary = "Danh sách hóa đơn của Khách thuê (kèm mã VietQR)")
    public ResponseEntity<ApiResponse<List<InvoiceResponse>>> listMyInvoices(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(tenantBillingService.listTenantInvoices(principal)));
    }

    @GetMapping("/invoices/{invoiceId}")
    @Operation(summary = "Chi tiết một hóa đơn của Khách thuê")
    public ResponseEntity<ApiResponse<InvoiceResponse>> getMyInvoice(
            @PathVariable UUID invoiceId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(tenantBillingService.getTenantInvoice(invoiceId, principal)));
    }

    @GetMapping("/invoices/{invoiceId}/pdf")
    @Operation(summary = "Lấy đường dẫn tải phiếu thu PDF có mã VietQR")
    public ResponseEntity<ApiResponse<DocumentUrlResponse>> getMyInvoicePdf(
            @PathVariable UUID invoiceId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(tenantBillingService.getTenantInvoicePdfUrl(invoiceId, principal)));
    }

    @GetMapping("/meter-readings")
    @Operation(summary = "Xem chỉ số và ảnh chụp công tơ điện nước phòng đang thuê")
    public ResponseEntity<ApiResponse<List<MeterReadingResponse>>> listMyMeterReadings(
            @RequestParam(required = false) String billingMonth,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                tenantBillingService.listTenantMeterReadings(billingMonth, principal)
        ));
    }
}
