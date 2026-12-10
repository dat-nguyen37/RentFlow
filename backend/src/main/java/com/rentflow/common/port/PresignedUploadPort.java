package com.rentflow.common.port;

import java.time.Duration;

public interface PresignedUploadPort {

    PresignedUrlResult generatePutUrl(String bucket, String objectKey, String contentType, Duration ttl);

    String generateGetUrl(String bucket, String objectKey, Duration ttl);

    record PresignedUrlResult(String uploadUrl, String objectKey, String publicUrl) {}
}
