package com.rentflow.infrastructure.storage;

import com.rentflow.common.exception.BusinessException;
import com.rentflow.common.exception.ErrorCode;
import com.rentflow.common.port.DocumentStoragePort;
import com.rentflow.common.port.PresignedUploadPort;
import com.rentflow.config.MinioProperties;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

@Slf4j
@Component
@RequiredArgsConstructor
public class MinioStorageAdapter implements PresignedUploadPort, DocumentStoragePort {

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;
    private final MinioProperties minioProperties;

    @Override
    public PresignedUrlResult generatePutUrl(String bucket, String objectKey, String contentType, Duration ttl) {
        try {
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(objectKey)
                    .contentType(contentType)
                    .build();

            PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
                    .signatureDuration(ttl)
                    .putObjectRequest(putObjectRequest)
                    .build();

            String uploadUrl = s3Presigner.presignPutObject(presignRequest).url().toString();
            String publicUrl = buildPublicUrl(bucket, objectKey);
            return new PresignedUrlResult(uploadUrl, objectKey, publicUrl);
        } catch (Exception ex) {
            log.error("Failed to generate presigned PUT URL for {}/{}", bucket, objectKey, ex);
            throw new BusinessException(ErrorCode.STORAGE_ERROR, "Không thể tạo đường dẫn tải tệp lên", ex);
        }
    }

    @Override
    public String generateGetUrl(String bucket, String objectKey, Duration ttl) {
        try {
            GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                    .bucket(bucket)
                    .key(objectKey)
                    .build();

            GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                    .signatureDuration(ttl)
                    .getObjectRequest(getObjectRequest)
                    .build();

            return s3Presigner.presignGetObject(presignRequest).url().toString();
        } catch (Exception ex) {
            log.error("Failed to generate presigned GET URL for {}/{}", bucket, objectKey, ex);
            throw new BusinessException(ErrorCode.STORAGE_ERROR, "Không thể tạo đường dẫn xem tệp", ex);
        }
    }

    @Override
    public String uploadBytes(String bucket, String objectKey, byte[] content, String contentType) {
        try {
            PutObjectRequest request = PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(objectKey)
                    .contentType(contentType)
                    .build();
            s3Client.putObject(request, RequestBody.fromBytes(content));
            return objectKey;
        } catch (Exception ex) {
            log.error("Failed to upload bytes to {}/{}", bucket, objectKey, ex);
            throw new BusinessException(ErrorCode.STORAGE_ERROR, "Không thể lưu tệp vào hệ thống lưu trữ", ex);
        }
    }

    @Override
    public byte[] downloadBytes(String bucket, String objectKey) {
        try {
            GetObjectRequest request = GetObjectRequest.builder()
                    .bucket(bucket)
                    .key(objectKey)
                    .build();
            ResponseBytes<GetObjectResponse> response = s3Client.getObjectAsBytes(request);
            return response.asByteArray();
        } catch (Exception ex) {
            log.error("Failed to download bytes from {}/{}", bucket, objectKey, ex);
            throw new BusinessException(ErrorCode.STORAGE_ERROR, "Không thể tải tệp từ hệ thống lưu trữ", ex);
        }
    }

    @Override
    public void deleteObject(String bucket, String objectKey) {
        try {
            DeleteObjectRequest request = DeleteObjectRequest.builder()
                    .bucket(bucket)
                    .key(objectKey)
                    .build();
            s3Client.deleteObject(request);
        } catch (Exception ex) {
            log.error("Failed to delete object {}/{}", bucket, objectKey, ex);
            throw new BusinessException(ErrorCode.STORAGE_ERROR, "Không thể xóa tệp khỏi hệ thống lưu trữ", ex);
        }
    }

    private String buildPublicUrl(String bucket, String objectKey) {
        String base = minioProperties.getPublicEndpoint() != null
                ? minioProperties.getPublicEndpoint()
                : minioProperties.getEndpoint();
        String normalizedBase = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
        return normalizedBase + "/" + bucket + "/" + objectKey;
    }
}
