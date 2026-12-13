package com.rentflow.module.payment.controller;

import com.rentflow.module.payment.dto.SepayWebhookPayload;
import com.rentflow.module.payment.dto.SepayWebhookResult;
import com.rentflow.module.payment.service.SepayWebhookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public/webhooks/sepay")
@RequiredArgsConstructor
@Tag(name = "SePay Webhook", description = "Webhook nhận biến động số dư ngân hàng từ SePay để tự động gạch nợ hóa đơn VietQR")
public class SepayWebhookController {

    private final SepayWebhookService sepayWebhookService;

    @PostMapping
    @Operation(summary = "Nhận webhook SePay (Header: Authorization: Apikey <SEPAY_WEBHOOK_API_KEY>)")
    public ResponseEntity<SepayWebhookResult> handleWebhook(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody SepayWebhookPayload payload
    ) {
        SepayWebhookResult result = sepayWebhookService.processWebhook(authorization, payload);
        return ResponseEntity.ok(result);
    }
}
