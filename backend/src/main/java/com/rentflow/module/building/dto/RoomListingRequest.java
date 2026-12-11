package com.rentflow.module.building.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RoomListingRequest(
        @NotNull(message = "Trạng thái đăng tin không được để trống")
        Boolean isListed,

        @Size(max = 255, message = "Tiêu đề đăng tin tối đa 255 ký tự")
        String listingTitle,

        String description
) {}
