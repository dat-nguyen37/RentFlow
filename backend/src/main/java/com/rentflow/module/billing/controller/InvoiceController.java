package com.rentflow.module.billing.controller;

import com.rentflow.common.dto.ApiResponse;
import com.rentflow.module.billing.domain.InvoiceStatus;
import com.rentflow.module.billing.dto.AddInvoiceAdjustmentRequest;
import com.rentflow.module.billing.dto.GenerateBatchInvoicesRequest;
import com.rentflow.module.billing.dto.InvoiceResponse;
import com.rentflow.module.billing.service.InvoiceCalculationService;
import com.rentflow.module.billing.service.InvoiceIssuanceService;
import com.rentflow.module.contract.dto.DocumentUrlResponse;
import com.rentflow.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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
@RequestMapping("/api/v1/manage/invoices")
@RequiredArgsConstructor
@Tag(name = "Manage Invoices", description = "Tính hóa đơn hàng loạt, phát hành VietQR PDF & gửi thông báo")
public class InvoiceController {

    private final InvoiceCalculationService invoiceCalculationService;
    private final InvoiceIssuanceService invoiceIssuanceService;

    @GetMapping
    @Operation(summary = "Danh sách hóa đơn theo khu trọ, kỳ và trạng thái")
    public ResponseEntity<ApiResponse<List<InvoiceResponse>>> listInvoices(
            @RequestParam(required = false) UUID buildingId,
            @RequestParam(required = false) String billingMonth,
            @RequestParam(required = false) InvoiceStatus status,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                invoiceCalculationService.listManageInvoices(buildingId, billingMonth, status, principal)
        ));
    }

    @GetMapping("/{invoiceId}")
    @Operation(summary = "Xem chi tiết hóa đơn kèm danh sách hạng mục và mã VietQR")
    public ResponseEntity<ApiResponse<InvoiceResponse>> getInvoice(
            @PathVariable UUID invoiceId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                invoiceCalculationService.getManageInvoice(invoiceId, principal)
        ));
    }

    @PostMapping("/generate-batch")
    @Operation(summary = "Tính hóa đơn hàng loạt cho toàn bộ hợp đồng ACTIVE trong khu trọ theo kỳ")
    public ResponseEntity<ApiResponse<List<InvoiceResponse>>> generateBatch(
            @Valid @RequestBody GenerateBatchInvoicesRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        List<InvoiceResponse> generated = invoiceCalculationService.generateBatchInvoices(request, principal);
        String msg = generated.isEmpty()
                ? "Không có hợp đồng mới nào cần lập hóa đơn cho kỳ " + request.billingMonth()
                : "Đã tính thành công " + generated.size() + " hóa đơn nháp cho kỳ " + request.billingMonth();
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(generated, msg));
    }

    @PostMapping("/{invoiceId}/adjustments")
    @Operation(summary = "Cộng/trừ khoản phát sinh đột xuất trên hóa đơn Nháp")
    public ResponseEntity<ApiResponse<InvoiceResponse>> addAdjustment(
            @PathVariable UUID invoiceId,
            @Valid @RequestBody AddInvoiceAdjustmentRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                invoiceCalculationService.addAdjustment(invoiceId, request, principal),
                "Đã cập nhật khoản điều chỉnh phát sinh"
        ));
    }

    @PostMapping("/{invoiceId}/issue")
    @Operation(summary = "Phát hành hóa đơn (kích hoạt Async tạo PDF VietQR + gửi Email & thông báo In-App)")
    public ResponseEntity<ApiResponse<InvoiceResponse>> issueInvoice(
            @PathVariable UUID invoiceId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                invoiceIssuanceService.issueInvoice(invoiceId, principal),
                "Đã phát hành hóa đơn và đang gửi phiếu thu VietQR PDF tới khách thuê"
        ));
    }

    @PostMapping("/issue-batch")
    @Operation(summary = "Phát hành hàng loạt tất cả hóa đơn Nháp của khu trọ trong kỳ")
    public ResponseEntity<ApiResponse<List<InvoiceResponse>>> issueBatch(
            @RequestParam UUID buildingId,
            @RequestParam String billingMonth,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        List<InvoiceResponse> issued = invoiceIssuanceService.issueBatchDraftInvoices(buildingId, billingMonth, principal);
        return ResponseEntity.ok(ApiResponse.ok(
                issued,
                "Đã phát hành " + issued.size() + " hóa đơn kỳ " + billingMonth
        ));
    }

    @GetMapping("/{invoiceId}/pdf")
    @Operation(summary = "Lấy Presigned GET URL tải phiếu thu PDF có mã VietQR")
    public ResponseEntity<ApiResponse<DocumentUrlResponse>> getInvoicePdf(
            @PathVariable UUID invoiceId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                invoiceCalculationService.getInvoicePdfUrl(invoiceId, principal)
        ));
    }
}
