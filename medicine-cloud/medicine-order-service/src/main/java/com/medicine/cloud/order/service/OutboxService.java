package com.medicine.cloud.order.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medicine.cloud.order.entity.OutboxEventEntity;
import com.medicine.cloud.order.mapper.OutboxEventMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class OutboxService {
    private final OutboxEventMapper outboxEventMapper;
    private final ObjectMapper objectMapper;

    public OutboxService(OutboxEventMapper outboxEventMapper, ObjectMapper objectMapper) {
        this.outboxEventMapper = outboxEventMapper;
        this.objectMapper = objectMapper;
    }

    public String append(String eventType, Long orderId) {
        String eventId = UUID.randomUUID().toString();
        Map<String, Object> payload = new LinkedHashMap<String, Object>();
        payload.put("eventId", eventId);
        payload.put("eventType", eventType);
        payload.put("orderId", orderId);
        payload.put("occurredAt", LocalDateTime.now().toString());

        OutboxEventEntity event = new OutboxEventEntity();
        event.setEventId(eventId);
        event.setAggregateId(String.valueOf(orderId));
        event.setEventType(eventType);
        event.setPayload(toJson(payload));
        event.setStatus("NEW");
        event.setRetryCount(0);
        outboxEventMapper.insert(event);
        return eventId;
    }

    private String toJson(Map<String, Object> payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Cannot serialize order domain event", exception);
        }
    }
}
