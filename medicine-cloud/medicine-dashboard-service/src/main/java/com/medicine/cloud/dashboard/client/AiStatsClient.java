package com.medicine.cloud.dashboard.client;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.Map;
@FeignClient(name="medicine-ai-chat-service") public interface AiStatsClient { @GetMapping("/internal/ai-chat/stats") Map<String,Object> stats(); }
