package com.rentflow.module.contract.dto;

import jakarta.validation.constraints.NotBlank;

public record SignContractRequest(
        @NotBlank(message = "Dữ liệu chữ ký không được để trống")
        String signatureBase64,

        /**
         * Optional override when Landlord/Manager captures in-person signature ("LANDLORD" or "TENANT").
         * Tenant portal endpoint always signs as TENANT.
         */
        String signerSide
) {}
