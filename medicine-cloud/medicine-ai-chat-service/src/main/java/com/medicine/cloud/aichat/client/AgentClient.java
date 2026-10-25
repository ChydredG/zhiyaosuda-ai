package com.medicine.cloud.aichat.client;

import com.medicine.cloud.common.exception.BusinessException;
import com.medicine.cloud.common.observability.RequestIdFilter;
import com.medicine.cloud.common.security.SecurityHeaders;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Component
public class AgentClient {
    private final RestTemplate restTemplate;
    private final String baseUrl;
    private final String serviceToken;

    public AgentClient(RestTemplate restTemplate,
                       @Value("${medicine.agent.base-url}") String baseUrl,
                       @Value("${medicine.agent.service-token}") String serviceToken) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
        this.serviceToken = serviceToken;
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> run(Map<String, Object> request) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set(SecurityHeaders.INTERNAL_TOKEN, serviceToken);
        String requestId = MDC.get(RequestIdFilter.MDC_KEY);
        if (requestId != null) headers.set(SecurityHeaders.REQUEST_ID, requestId);
        ResponseEntity<Map> response = restTemplate.exchange(baseUrl, HttpMethod.POST,
                new HttpEntity<Map<String, Object>>(request, headers), Map.class);
        if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
            throw new BusinessException("AGENT_UNAVAILABLE", "AI 服务暂不可用");
        }
        return (Map<String, Object>) response.getBody();
    }
}
