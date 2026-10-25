package com.medicine.cloud.inventory.service;

import com.medicine.cloud.inventory.mapper.InventoryReservationMapper;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ExpiredReservationSchedulerTest {
    @Test
    void releasesEveryExpiredReservationInBatch() {
        InventoryReservationMapper mapper = mock(InventoryReservationMapper.class);
        InventoryService inventoryService = mock(InventoryService.class);
        when(mapper.selectExpiredReservationNos(100)).thenReturn(Arrays.asList("r1", "r2"));
        ExpiredReservationScheduler scheduler = new ExpiredReservationScheduler(
                mapper, inventoryService, new SimpleMeterRegistry(), 100);

        scheduler.releaseExpiredReservations();

        verify(inventoryService).release("r1", "库存预占超时自动释放");
        verify(inventoryService).release("r2", "库存预占超时自动释放");
    }
}
