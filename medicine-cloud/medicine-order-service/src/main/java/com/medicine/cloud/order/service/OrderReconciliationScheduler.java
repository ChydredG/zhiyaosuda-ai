package com.medicine.cloud.order.service;

import com.medicine.cloud.order.entity.OrderEntity;
import com.medicine.cloud.order.mapper.OrderMapper;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class OrderReconciliationScheduler {
    private static final Logger LOGGER = LoggerFactory.getLogger(OrderReconciliationScheduler.class);
    private final OrderMapper orderMapper;
    private final OrderReconciliationService reconciliationService;
    private final int batchSize;
    private final Counter repairedCounter;
    private final Counter failedCounter;

    public OrderReconciliationScheduler(OrderMapper orderMapper,
                                        OrderReconciliationService reconciliationService,
                                        MeterRegistry meterRegistry,
                                        @Value("${medicine.reconciliation.batch-size:50}") int batchSize) {
        this.orderMapper = orderMapper;
        this.reconciliationService = reconciliationService;
        this.batchSize = batchSize;
        this.repairedCounter = meterRegistry.counter("medicine.orders.reconciliation.repaired");
        this.failedCounter = meterRegistry.counter("medicine.orders.reconciliation.failed");
    }

    @Scheduled(initialDelayString = "${medicine.reconciliation.initial-delay-ms:15000}",
            fixedDelayString = "${medicine.reconciliation.fixed-delay-ms:30000}")
    public void reconcileInventoryExceptions() {
        List<OrderEntity> orders = orderMapper.selectInventoryExceptions(batchSize);
        for (OrderEntity order : orders) {
            try {
                String result = reconciliationService.reconcile(order.getId());
                if ("PAID".equals(result) || "CANCELLED".equals(result)) {
                    repairedCounter.increment();
                    LOGGER.info("Reconciled inventory exception order {}, result={}", order.getId(), result);
                }
            } catch (Exception exception) {
                failedCounter.increment();
                LOGGER.warn("Failed to reconcile inventory exception order {}", order.getId(), exception);
            }
        }
    }
}
