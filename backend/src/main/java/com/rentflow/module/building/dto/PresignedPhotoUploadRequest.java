package com.rentflow.module.building.dto;

import jakarta.validation.constraints.NotBlank;

public record PresignedPhotoUploadRequest(
        @NotBlank(message = "Tên tệp không được để trống")
        String fileName,

        @NotBlank(message = "Loại tệp (Content-Type) không được để trống")
        String contentType
) {}
