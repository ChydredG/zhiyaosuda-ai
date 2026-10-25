package com.medicine.cloud.order.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medicine.cloud.order.entity.OutboxEventEntity;
import com.medicine.cloud.order.mapper.OutboxEventMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class OutboxServiceTest {
    @Test
    void appendPersistsSerializableDomainEvent() throws Exception {
        OutboxEventMapper mapper = mock(OutboxEventMapper.class);
        ObjectMapper objectMapper = new ObjectMapper();
        OutboxService service = new OutboxService(mapper, objectMapper);

        String eventId = service.append("ORDER_PAID", 42L);

        ArgumentCaptor<OutboxEventEntity> captor = ArgumentCaptor.forClass(OutboxEventEntity.class);
        verify(mapper).insert(captor.capture());
        OutboxEventEntity event = captor.getValue();
        JsonNode payload = objectMapper.readTree(event.getPayload());
        assertThat(event.getEventId()).isEqualTo(eventId);
        assertThat(event.getAggregateId()).isEqualTo("42");
        assertThat(event.getEventType()).isEqualTo("ORDER_PAID");
        assertThat(event.getStatus()).isEqualTo("NEW");
        assertThat(event.getRetryCount()).isZero();
        assertThat(payload.get("eventId").asText()).isEqualTo(eventId);
        assertThat(payload.get("orderId").asLong()).isEqualTo(42L);
    }
}
