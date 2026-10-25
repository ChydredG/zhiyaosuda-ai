package com.medicine.cloud.dashboard.client;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.Map;
@FeignClient(name="medicine-inventory-service") public interface InventoryStatsClient { @GetMapping("/internal/inventory/stats") Map<String,Object> stats(); }
