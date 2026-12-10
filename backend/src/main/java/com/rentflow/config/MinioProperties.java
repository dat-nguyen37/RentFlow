package com.rentflow.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.minio")
public class MinioProperties {

    private String endpoint;
    private String publicEndpoint;
    private String accessKey;
    private String secretKey;
    private String region = "ap-southeast-1";
    private Buckets buckets = new Buckets();

    @Getter
    @Setter
    public static class Buckets {
        private String roomPhotos = "room-photos";
        private String meterPhotos = "meter-photos";
        private String documentsPdf = "documents-pdf";
    }
}
