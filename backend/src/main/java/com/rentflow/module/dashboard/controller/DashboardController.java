package com.rentflow.module.dashboard.controller;

import com.rentflow.common.dto.ApiResponse;
import com.rentflow.module.dashboard.dto.DashboardSummaryResponse;
import com.rentflow.module.dashboard.service.DashboardService;
import com.rentflow.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/manage/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboard", description = "Báo cáo Doanh thu – Chi phí – Lợi nhuận ròng, Công nợ và Tỷ lệ lấp đầy")
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping
    @Operation(summary = "Tổng hợp số liệu vận hành và biểu đồ lợi nhuận theo tháng")
    public ResponseEntity<ApiResponse<DashboardSummaryResponse>> getDashboard(
            @RequestParam(required = false) UUID buildingId,
            @RequestParam(defaultValue = "6") int months,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                dashboardService.getSummary(buildingId, months, principal)
        ));
    }
}
