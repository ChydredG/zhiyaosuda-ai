package com.medicine.cloud.gateway.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

@Component
@ConfigurationProperties(prefix = "medicine.gateway.security")
public class GatewaySecurityProperties {
    private String gatewayToken;
    private String internalToken;
    private List<String> publicPaths = Arrays.asList(
            "/actuator/**",
            "/api/common/**",
            "/api/user/auth/sms-code",
            "/api/user/auth/sms-login",
            "/api/user/catalog/**",
            "/api/user/drugs/**",
            "/api/admin/auth/login",
            "/api/rider/auth/sms-code",
            "/api/rider/auth/login"
    );

    public String getGatewayToken() { return gatewayToken; }
    public void setGatewayToken(String gatewayToken) { this.gatewayToken = gatewayToken; }
    public String getInternalToken() { return internalToken; }
    public void setInternalToken(String internalToken) { this.internalToken = internalToken; }
    public List<String> getPublicPaths() { return publicPaths; }
    public void setPublicPaths(List<String> publicPaths) { this.publicPaths = publicPaths; }
}
