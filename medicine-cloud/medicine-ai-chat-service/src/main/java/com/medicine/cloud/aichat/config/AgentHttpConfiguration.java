package com.medicine.cloud.aichat.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;

@Configuration
public class AgentHttpConfiguration {
    @Bean
    public RestTemplate agentRestTemplate(RestTemplateBuilder builder,
                                           @Value("${medicine.agent.read-timeout-ms:60000}") long timeout) {
        return builder.setConnectTimeout(Duration.ofSeconds(3)).setReadTimeout(Duration.ofMillis(timeout)).build();
    }
}
