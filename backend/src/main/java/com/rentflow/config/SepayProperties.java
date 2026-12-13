package com.rentflow.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.sepay")
public class SepayProperties {

    private boolean enabled = true;
    private String apiKey = "rentflow-dev-sepay-key";
}
