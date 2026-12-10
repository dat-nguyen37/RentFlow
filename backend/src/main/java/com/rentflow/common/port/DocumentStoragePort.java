package com.rentflow.common.port;

public interface DocumentStoragePort {

    String uploadBytes(String bucket, String objectKey, byte[] content, String contentType);

    byte[] downloadBytes(String bucket, String objectKey);

    void deleteObject(String bucket, String objectKey);
}
