package com.medicine.cloud.dashboard.client;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.Map;
@FeignClient(name="medicine-catalog-service") public interface CatalogStatsClient { @GetMapping("/internal/catalog/stats") Map<String,Object> stats(); }
