package com.rentflow.module.payment.controller;

import com.rentflow.common.dto.ApiResponse;
import com.rentflow.module.payment.dto.PaymentTransactionResponse;
import com.rentflow.module.payment.dto.RecordPaymentRequest;
import com.rentflow.module.payment.dto.SepayWebhookResult;
import com.rentflow.module.payment.service.PaymentService;
import com.rentflow.module.payment.service.SepayWebhookService;
import com.rentflow.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.math.BigDecimal;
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
@RequestMapping("/api/v1/manage/invoices/{invoiceId}/payments")
@RequiredArgsConstructor
@Tag(name = "Payments", description = "Ghi nhận thanh toán toàn phần hoặc từng phần cho hóa đơn")
public class PaymentController {

    private final PaymentService paymentService;
    private final SepayWebhookService sepayWebhookService;

    @GetMapping
    @Operation(summary = "Lịch sử các giao dịch thanh toán của hóa đơn")
    public ResponseEntity<ApiResponse<List<PaymentTransactionResponse>>> listPayments(
            @PathVariable UUID invoiceId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(paymentService.listInvoicePayments(invoiceId, principal)));
    }

    @PostMapping
    @Operation(summary = "Ghi nhận thanh toán (toàn phần / từng phần)")
    public ResponseEntity<ApiResponse<PaymentTransactionResponse>> recordPayment(
            @PathVariable UUID invoiceId,
            @Valid @RequestBody RecordPaymentRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        PaymentTransactionResponse saved = paymentService.recordPayment(invoiceId, request, principal);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(saved, "Ghi nhận thanh toán thành công"));
    }

    @PostMapping("/simulate-sepay")
    @Operation(summary = "Giả lập Webhook SePay tiền về để test tự động gạch nợ trên môi trường Local")
    public ResponseEntity<ApiResponse<SepayWebhookResult>> simulateSepay(
            @PathVariable UUID invoiceId,
            @RequestParam(required = false) BigDecimal amount,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        SepayWebhookResult result = sepayWebhookService.simulateForInvoice(invoiceId, amount, principal);
        return ResponseEntity.ok(ApiResponse.ok(result, result.message()));
    }
}
