package com.medicine.cloud.inventory.service;

import com.medicine.cloud.inventory.mapper.InventoryReservationMapper;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ExpiredReservationScheduler {
    private static final Logger LOGGER = LoggerFactory.getLogger(ExpiredReservationScheduler.class);
    private final InventoryReservationMapper reservationMapper;
    private final InventoryService inventoryService;
    private final int batchSize;
    private final Counter releasedCounter;
    private final Counter failedCounter;

    public ExpiredReservationScheduler(InventoryReservationMapper reservationMapper,
                                       InventoryService inventoryService,
                                       MeterRegistry meterRegistry,
                                       @Value("${medicine.inventory.expire-batch-size:100}") int batchSize) {
        this.reservationMapper = reservationMapper;
        this.inventoryService = inventoryService;
        this.batchSize = batchSize;
        this.releasedCounter = meterRegistry.counter("medicine.inventory.reservations.expired.released");
        this.failedCounter = meterRegistry.counter("medicine.inventory.reservations.expired.failed");
    }

    @Scheduled(initialDelayString = "${medicine.inventory.expire-initial-delay-ms:10000}",
            fixedDelayString = "${medicine.inventory.expire-fixed-delay-ms:30000}")
    public void releaseExpiredReservations() {
        List<String> reservationNos = reservationMapper.selectExpiredReservationNos(batchSize);
        for (String reservationNo : reservationNos) {
            try {
                inventoryService.release(reservationNo, "库存预占超时自动释放");
                releasedCounter.increment();
                LOGGER.info("Released expired inventory reservation {}", reservationNo);
            } catch (Exception exception) {
                failedCounter.increment();
                LOGGER.warn("Failed to release expired inventory reservation {}", reservationNo, exception);
            }
        }
    }
}
