package com.medicine.cloud.delivery.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Qualifier;

@Configuration
public class RabbitConfiguration {
    public static final String DOMAIN_EXCHANGE = "medicine.domain.events";
    public static final String DEAD_LETTER_EXCHANGE = "medicine.domain.events.dlx";
    public static final String ORDER_EVENTS_QUEUE = "medicine.delivery.order-events";
    public static final String ORDER_EVENTS_DEAD_QUEUE = "medicine.delivery.order-events.dlq";

    @Bean
    public TopicExchange medicineDomainEventsExchange() {
        return new TopicExchange(DOMAIN_EXCHANGE, true, false);
    }

    @Bean
    public DirectExchange medicineDomainEventsDeadLetterExchange() {
        return new DirectExchange(DEAD_LETTER_EXCHANGE, true, false);
    }

    @Bean
    public Queue deliveryOrderEventsQueue() {
        return QueueBuilder.durable(ORDER_EVENTS_QUEUE)
                .deadLetterExchange(DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey("delivery.order-events.dead")
                .build();
    }

    @Bean
    public Queue deliveryOrderEventsDeadQueue() {
        return QueueBuilder.durable(ORDER_EVENTS_DEAD_QUEUE).build();
    }

    @Bean
    public Binding deliveryOrderEventsBinding(
            @Qualifier("deliveryOrderEventsQueue") Queue deliveryOrderEventsQueue,
            TopicExchange medicineDomainEventsExchange) {
        return BindingBuilder.bind(deliveryOrderEventsQueue)
                .to(medicineDomainEventsExchange).with("order.#");
    }

    @Bean
    public Binding deliveryOrderEventsDeadBinding(
            @Qualifier("deliveryOrderEventsDeadQueue") Queue deliveryOrderEventsDeadQueue,
            DirectExchange medicineDomainEventsDeadLetterExchange) {
        return BindingBuilder.bind(deliveryOrderEventsDeadQueue)
                .to(medicineDomainEventsDeadLetterExchange).with("delivery.order-events.dead");
    }
}
