package com.rentflow.module.expense.controller;

import com.rentflow.common.dto.ApiResponse;
import com.rentflow.module.expense.domain.ExpenseCategory;
import com.rentflow.module.expense.dto.CashflowSummaryResponse;
import com.rentflow.module.expense.dto.ExpenseRequest;
import com.rentflow.module.expense.dto.ExpenseResponse;
import com.rentflow.module.expense.service.ExpenseService;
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
@RequestMapping("/api/v1/manage/expenses")
@RequiredArgsConstructor
@Tag(name = "Building Expenses", description = "Quản lý Chi phí vận hành khu trọ và tổng hợp dòng tiền Thu - Chi")
public class ExpenseController {

    private final ExpenseService expenseService;

    @GetMapping
    @Operation(summary = "Danh sách chi phí vận hành theo khu trọ, tháng và danh mục")
    public ResponseEntity<ApiResponse<List<ExpenseResponse>>> listExpenses(
            @RequestParam(required = false) UUID buildingId,
            @RequestParam(required = false) String month,
            @RequestParam(required = false) ExpenseCategory category,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                expenseService.listExpenses(buildingId, month, category, principal)
        ));
    }

    @GetMapping("/cashflow")
    @Operation(summary = "Tổng hợp dòng tiền Thu - Chi - Lợi nhuận ròng theo tháng")
    public ResponseEntity<ApiResponse<CashflowSummaryResponse>> getCashflow(
            @RequestParam(required = false) UUID buildingId,
            @RequestParam(required = false) String month,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                expenseService.getMonthlyCashflow(buildingId, month, principal)
        ));
    }

    @PostMapping
    @Operation(summary = "Ghi nhận khoản chi vận hành mới")
    public ResponseEntity<ApiResponse<ExpenseResponse>> createExpense(
            @Valid @RequestBody ExpenseRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        ExpenseResponse created = expenseService.createExpense(request, principal);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Đã ghi nhận khoản chi vận hành"));
    }

    @PutMapping("/{expenseId}")
    @Operation(summary = "Cập nhật khoản chi vận hành")
    public ResponseEntity<ApiResponse<ExpenseResponse>> updateExpense(
            @PathVariable UUID expenseId,
            @Valid @RequestBody ExpenseRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                expenseService.updateExpense(expenseId, request, principal),
                "Đã cập nhật khoản chi vận hành"
        ));
    }

    @DeleteMapping("/{expenseId}")
    @Operation(summary = "Xóa khoản chi vận hành")
    public ResponseEntity<ApiResponse<Void>> deleteExpense(
            @PathVariable UUID expenseId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        expenseService.deleteExpense(expenseId, principal);
        return ResponseEntity.ok(ApiResponse.okMessage("Đã xóa khoản chi vận hành"));
    }
}
