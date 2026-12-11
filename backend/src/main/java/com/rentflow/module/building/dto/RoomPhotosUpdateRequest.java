package com.rentflow.module.building.dto;

import jakarta.validation.constraints.NotNull;
import java.util.List;

public record RoomPhotosUpdateRequest(
        @NotNull(message = "Danh sách ảnh không được để trống")
        List<String> photos
) {}
