package com.medicine.cloud.delivery.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medicine.cloud.delivery.config.RabbitConfiguration;
import com.medicine.cloud.delivery.mapper.OrderEventInboxMapper;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Component
public class OrderEventConsumer {
    private static final Logger LOGGER = LoggerFactory.getLogger(OrderEventConsumer.class);
    private final OrderEventInboxMapper inboxMapper;
    private final ObjectMapper objectMapper;
    private final Counter consumedCounter;
    private final Counter duplicateCounter;

    public OrderEventConsumer(OrderEventInboxMapper inboxMapper,
                              ObjectMapper objectMapper,
                              MeterRegistry meterRegistry) {
        this.inboxMapper = inboxMapper;
        this.objectMapper = objectMapper;
        this.consumedCounter = meterRegistry.counter("medicine.order.events.consumed");
        this.duplicateCounter = meterRegistry.counter("medicine.order.events.duplicate");
    }

    @RabbitListener(queues = RabbitConfiguration.ORDER_EVENTS_QUEUE)
    @Transactional
    public void consume(String payload) throws Exception {
        JsonNode root = objectMapper.readTree(payload);
        String eventId = text(root, "eventId");
        String eventType = text(root, "eventType");
        Long orderId = root.hasNonNull("orderId") ? root.get("orderId").asLong() : null;
        if (!StringUtils.hasText(eventId) || !StringUtils.hasText(eventType) || orderId == null) {
            throw new IllegalArgumentException("Order event is missing eventId, eventType or orderId");
        }
        if (inboxMapper.insertIgnore(eventId, eventType, orderId, payload) == 0) {
            duplicateCounter.increment();
            LOGGER.debug("Ignored duplicate order event {}", eventId);
            return;
        }
        consumedCounter.increment();
        LOGGER.info("Consumed order event eventId={}, type={}, orderId={}", eventId, eventType, orderId);
    }

    private String text(JsonNode root, String field) {
        return root.hasNonNull(field) ? root.get(field).asText() : null;
    }
}
