package com.rentflow.module.contract.dto;

import java.math.BigDecimal;
import java.util.List;

public record TerminationSettlementPreviewResponse(
        BigDecimal depositAmount,
        BigDecimal finalUtilityDeduction,
        BigDecimal assetDamageDeduction,
        BigDecimal depositRefundAmount,
        List<String> breakdownLines
) {}
