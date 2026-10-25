package com.medicine.cloud.delivery.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medicine.cloud.delivery.mapper.OrderEventInboxMapper;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrderEventConsumerTest {
    @Test
    void persistsEventUsingEventIdAsIdempotencyKey() throws Exception {
        OrderEventInboxMapper mapper = mock(OrderEventInboxMapper.class);
        String payload = "{\"eventId\":\"event-1\",\"eventType\":\"ORDER_PAID\",\"orderId\":9}";
        when(mapper.insertIgnore("event-1", "ORDER_PAID", 9L, payload)).thenReturn(1);
        OrderEventConsumer consumer = new OrderEventConsumer(
                mapper, new ObjectMapper(), new SimpleMeterRegistry());

        consumer.consume(payload);

        verify(mapper).insertIgnore("event-1", "ORDER_PAID", 9L, payload);
    }

    @Test
    void duplicateEventIsAcknowledgedWithoutSecondSideEffect() throws Exception {
        OrderEventInboxMapper mapper = mock(OrderEventInboxMapper.class);
        String payload = "{\"eventId\":\"event-2\",\"eventType\":\"ORDER_PREPARED\",\"orderId\":10}";
        when(mapper.insertIgnore("event-2", "ORDER_PREPARED", 10L, payload)).thenReturn(0);
        OrderEventConsumer consumer = new OrderEventConsumer(
                mapper, new ObjectMapper(), new SimpleMeterRegistry());

        consumer.consume(payload);

        verify(mapper).insertIgnore("event-2", "ORDER_PREPARED", 10L, payload);
    }

    @Test
    void malformedEventFailsSoListenerRetryAndDeadLetterCanRun() {
        OrderEventConsumer consumer = new OrderEventConsumer(
                mock(OrderEventInboxMapper.class), new ObjectMapper(), new SimpleMeterRegistry());

        assertThatThrownBy(() -> consumer.consume("{\"eventType\":\"ORDER_PAID\"}"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
