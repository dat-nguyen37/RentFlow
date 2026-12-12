package com.rentflow.module.marketplace.dto;

import jakarta.validation.constraints.Size;

public record CancelBookingRequest(
        @Size(max = 500, message = "Lý do hủy tối đa 500 ký tự")
        String reason
) {}
