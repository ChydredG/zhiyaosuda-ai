package com.medicine.cloud.order.service;

import com.medicine.cloud.order.entity.OutboxEventEntity;
import com.medicine.cloud.order.mapper.OutboxEventMapper;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
public class OutboxRelay {
    private static final Logger LOGGER = LoggerFactory.getLogger(OutboxRelay.class);
    private final OutboxEventMapper outboxEventMapper;
    private final RabbitTemplate rabbitTemplate;
    private final int batchSize;
    private final int maxRetries;
    private final long confirmTimeoutMs;
    private final Counter publishedCounter;
    private final Counter retryCounter;
    private final Counter deadCounter;

    public OutboxRelay(OutboxEventMapper outboxEventMapper,
                       RabbitTemplate rabbitTemplate,
                       MeterRegistry meterRegistry,
                       @Value("${medicine.outbox.batch-size:50}") int batchSize,
                       @Value("${medicine.outbox.max-retries:8}") int maxRetries,
                       @Value("${medicine.outbox.confirm-timeout-ms:5000}") long confirmTimeoutMs) {
        this.outboxEventMapper = outboxEventMapper;
        this.rabbitTemplate = rabbitTemplate;
        this.batchSize = batchSize;
        this.maxRetries = maxRetries;
        this.confirmTimeoutMs = confirmTimeoutMs;
        this.publishedCounter = meterRegistry.counter("medicine.outbox.published");
        this.retryCounter = meterRegistry.counter("medicine.outbox.retry");
        this.deadCounter = meterRegistry.counter("medicine.outbox.dead");
    }

    @PostConstruct
    public void recoverStaleClaims() {
        int recovered = outboxEventMapper.recoverStaleClaims(LocalDateTime.now().minusMinutes(1));
        if (recovered > 0) LOGGER.warn("Recovered {} stale outbox publisher claims", recovered);
    }

    @Scheduled(fixedDelayString = "${medicine.outbox.fixed-delay-ms:1000}")
    public void relay() {
        List<OutboxEventEntity> dueEvents = outboxEventMapper.selectDue(batchSize);
        for (OutboxEventEntity event : dueEvents) {
            if (outboxEventMapper.claim(event.getId()) != 1) continue;
            publish(event);
        }
    }

    private void publish(OutboxEventEntity event) {
        try {
            CorrelationData correlationData = new CorrelationData(event.getEventId());
            Message message = new Message(event.getPayload().getBytes(StandardCharsets.UTF_8));
            message.getMessageProperties().setContentType("application/json");
            message.getMessageProperties().setContentEncoding(StandardCharsets.UTF_8.name());
            message.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
            message.getMessageProperties().setMessageId(event.getEventId());
            message.getMessageProperties().setHeader("eventType", event.getEventType());

            rabbitTemplate.send("medicine.domain.events",
                    "order." + event.getEventType().toLowerCase(), message, correlationData);
            CorrelationData.Confirm confirm = correlationData.getFuture()
                    .get(confirmTimeoutMs, TimeUnit.MILLISECONDS);
            if (!confirm.isAck()) throw new IllegalStateException("Broker nack: " + confirm.getReason());
            if (correlationData.getReturned() != null) {
                throw new IllegalStateException("Unroutable message: "
                        + correlationData.getReturned().getReplyText());
            }
            outboxEventMapper.markPublished(event.getId());
            publishedCounter.increment();
        } catch (Exception exception) {
            int attempts = event.getRetryCount() == null ? 1 : event.getRetryCount() + 1;
            boolean dead = attempts >= maxRetries;
            LocalDateTime nextRetry = dead ? null : LocalDateTime.now().plusSeconds(backoffSeconds(attempts));
            outboxEventMapper.markFailed(event.getId(), dead ? "DEAD" : "RETRY", nextRetry,
                    abbreviate(exception.getMessage()));
            if (dead) {
                deadCounter.increment();
                LOGGER.error("Outbox event {} entered DEAD state after {} attempts", event.getEventId(), attempts, exception);
            } else {
                retryCounter.increment();
                LOGGER.warn("Outbox event {} publish failed; retry {} scheduled", event.getEventId(), attempts, exception);
            }
        }
    }

    private long backoffSeconds(int attempts) {
        return Math.min(300L, 5L * (1L << Math.min(attempts - 1, 6)));
    }

    private String abbreviate(String value) {
        if (value == null) return "Unknown publish failure";
        return value.length() <= 1000 ? value : value.substring(0, 1000);
    }
}
