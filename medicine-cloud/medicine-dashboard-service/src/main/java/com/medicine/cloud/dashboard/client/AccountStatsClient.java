package com.medicine.cloud.dashboard.client;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.Map;
@FeignClient(name="medicine-account-service") public interface AccountStatsClient { @GetMapping("/internal/accounts/stats") Map<String,Object> stats(); }
