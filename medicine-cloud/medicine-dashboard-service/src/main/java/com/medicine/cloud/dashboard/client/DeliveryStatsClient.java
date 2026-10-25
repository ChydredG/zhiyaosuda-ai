package com.medicine.cloud.dashboard.client;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.Map;
@FeignClient(name="medicine-delivery-service") public interface DeliveryStatsClient { @GetMapping("/internal/delivery/stats") Map<String,Object> stats(); }
