package com.medicine.cloud.aichat.client;

import com.medicine.cloud.common.security.SecurityHeaders;
import com.medicine.cloud.contract.catalog.AiCandidateBatch;
import com.medicine.cloud.contract.catalog.AiCandidateBatch.Check;
import com.medicine.cloud.contract.catalog.AiCandidateBatch.Status;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.List;

@Component
public class CandidateVerifier {
    private final RestTemplate http;
    private final String url;
    private final String token;

    public CandidateVerifier(@Value("${medicine.catalog-base-url}") String baseUrl,
                             @Value("${medicine.internal-token}") String token) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(1500);
        factory.setReadTimeout(5000);
        this.http = new RestTemplate(factory);
        this.url = baseUrl + "/internal/catalog/ai/candidates/verify";
        this.token = token;
    }

    public List<Check> verify(List<AiCandidateBatch.Item> items) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set(SecurityHeaders.INTERNAL_TOKEN, token);
        AiCandidateBatch batch = new AiCandidateBatch();
        batch.items = items;
        try {
            Check[] checks = http.postForObject(url, new HttpEntity<>(batch, headers), Check[].class);
            if (checks != null) return Arrays.asList(checks);
        } catch (RestClientException unavailable) {
            // 不把下游错误正文带到前端或日志。
        }
        return java.util.Collections.singletonList(new Check(items.get(0), Status.INVENTORY_UNAVAILABLE));
    }
}
