package com.medicine.cloud.dashboard.client;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.Map;
@FeignClient(name="medicine-order-service") public interface OrderStatsClient { @GetMapping("/internal/orders/stats") Map<String,Object> stats(); }
