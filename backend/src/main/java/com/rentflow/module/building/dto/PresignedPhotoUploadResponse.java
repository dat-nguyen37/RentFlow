package com.rentflow.module.building.dto;

public record PresignedPhotoUploadResponse(
        String uploadUrl,
        String objectKey,
        String publicUrl
) {}
