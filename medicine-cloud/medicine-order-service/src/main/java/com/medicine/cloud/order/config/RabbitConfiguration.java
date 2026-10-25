package com.medicine.cloud.order.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfiguration {
    @Bean
    public TopicExchange medicineDomainEventsExchange() {
        return new TopicExchange("medicine.domain.events", true, false);
    }
}
