package com.medicine.common.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "medicine.ai")
@Data
public class InternalTokenProperties {

    private String baseUrl;
    private String serviceToken;
    private Integer connectTimeoutMs;
    private Integer readTimeoutMs;
}
