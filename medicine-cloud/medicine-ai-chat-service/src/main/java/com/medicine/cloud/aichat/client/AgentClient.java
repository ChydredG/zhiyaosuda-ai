package com.medicine.cloud.aichat.client;

import com.medicine.cloud.common.exception.BusinessException;
import com.medicine.cloud.common.observability.RequestIdFilter;
import com.medicine.cloud.common.security.SecurityHeaders;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.MDC;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.RestClientException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

@Component
public class AgentClient {
    private static final Logger LOGGER = LoggerFactory.getLogger(AgentClient.class);
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final String baseUrl;
    private final String serviceToken;

    public AgentClient(RestTemplate restTemplate, ObjectMapper objectMapper,
                       @Value("${medicine.agent.base-url}") String baseUrl,
                       @Value("${medicine.agent.service-token}") String serviceToken) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.baseUrl = baseUrl;
        this.serviceToken = serviceToken;
    }

    public Map<String, Object> run(Map<String, Object> request) {
        return execute(request, baseUrl, MediaType.APPLICATION_JSON,
                response -> objectMapper.readValue(response.getBody(), new TypeReference<Map<String, Object>>() {}));
    }

    public boolean cancel(String executionId) {
        try {
            String url = baseUrl.endsWith("/") ? baseUrl + "cancel" : baseUrl + "/cancel";
            return execute(java.util.Collections.singletonMap("executionId", executionId), url,
                    MediaType.APPLICATION_JSON, response ->
                            objectMapper.readTree(response.getBody()).path("stopped").asBoolean(false));
        } catch (RuntimeException ignored) {
            // 本地取消已持久化，上游超时不能把该轮重新变为可提交。
            LOGGER.warn("Agent stop not acknowledged");
            return false;
        }
    }

    public void stream(Map<String, Object> request,
                       BiConsumer<String, Map<String, Object>> listener) {
        execute(request, streamUrl(), MediaType.TEXT_EVENT_STREAM, response -> {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                    response.getBody(), StandardCharsets.UTF_8))) {
                readEvents(reader, objectMapper, (event, data) -> {
                    if ("error".equals(event)) {
                        throw new BusinessException("AGENT_UNAVAILABLE", "AI 服务暂不可用，请稍后重试。");
                    }
                    listener.accept(event, data);
                });
            }
            return Boolean.TRUE;
        });
    }

    private <T> T execute(Map<String, Object> request, String url, MediaType accept,
                          org.springframework.web.client.ResponseExtractor<T> reader) {
        try {
            // 直接序列化到请求流，避免 RestTemplate 的消息转换器在 DEBUG 下记录整个会话。
            T value = restTemplate.execute(url, HttpMethod.POST, httpRequest -> {
                HttpHeaders headers = httpRequest.getHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                headers.setAccept(java.util.Collections.singletonList(accept));
                internalHeaders(headers);
                objectMapper.writeValue(httpRequest.getBody(), request);
            }, response -> {
                if (!response.getStatusCode().is2xxSuccessful()) {
                    throw new BusinessException("AGENT_UNAVAILABLE", "AI 服务暂不可用");
                }
                return reader.extractData(response);
            });
            if (value != null) return value;
        } catch (RestClientException ignored) {
            // 不传播包含请求片段或上游错误正文的异常。
        }
        throw new BusinessException("AGENT_UNAVAILABLE", "AI 服务暂不可用");
    }

    static void readEvents(BufferedReader reader, ObjectMapper objectMapper,
                           BiConsumer<String, Map<String, Object>> listener) throws IOException {
        String event = "message";
        StringBuilder data = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            if (line.isEmpty()) {
                if (data.length() > 0) {
                    Map<String, Object> payload = objectMapper.readValue(
                            data.toString(), new TypeReference<Map<String, Object>>() { });
                    listener.accept(event, payload);
                }
                event = "message";
                data.setLength(0);
            } else if (line.startsWith("event:")) {
                event = line.substring(6).trim();
            } else if (line.startsWith("data:")) {
                if (data.length() > 0) data.append('\n');
                data.append(line.substring(5).trim());
            }
        }
        if (data.length() > 0) {
            Map<String, Object> payload = objectMapper.readValue(
                    data.toString(), new TypeReference<Map<String, Object>>() { });
            listener.accept(event, payload);
        }
    }

    private void internalHeaders(HttpHeaders headers) {
        headers.set(SecurityHeaders.INTERNAL_TOKEN, serviceToken);
        String requestId = MDC.get(RequestIdFilter.MDC_KEY);
        if (requestId != null) headers.set(SecurityHeaders.REQUEST_ID, requestId);
        String trace = UUID.randomUUID().toString().replace("-", "");
        headers.set("X-AI-Trace-Id", trace);
        LOGGER.info("agent_round trace={}", trace);
    }

    private String streamUrl() {
        return baseUrl.endsWith("/") ? baseUrl + "stream" : baseUrl + "/stream";
    }
}
