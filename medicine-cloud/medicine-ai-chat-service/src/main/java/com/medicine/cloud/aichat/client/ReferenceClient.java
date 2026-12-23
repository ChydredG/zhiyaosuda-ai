package com.medicine.cloud.aichat.client;

import com.medicine.cloud.common.security.SecurityHeaders;
import com.medicine.cloud.contract.catalog.ReviewedChapter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.List;

@Component
public class ReferenceClient {
    private final RestTemplate http;
    private final String url;
    private final HttpHeaders headers = new HttpHeaders();

    public ReferenceClient(RestTemplateBuilder builder, @Value("${medicine.catalog-base-url}") String base,
                           @Value("${medicine.internal-token}") String token) {
        http = builder.setConnectTimeout(Duration.ofSeconds(1)).setReadTimeout(Duration.ofSeconds(2)).build();
        url = base + "/internal/catalog/ai/references";
        headers.set(SecurityHeaders.INTERNAL_TOKEN, token);
        headers.setContentType(MediaType.APPLICATION_JSON);
    }

    public ReviewedChapter[] fetch(List<ReviewedChapter.Query> queries) {
        return http.postForObject(url, new HttpEntity<>(queries, headers), ReviewedChapter[].class);
    }
}
