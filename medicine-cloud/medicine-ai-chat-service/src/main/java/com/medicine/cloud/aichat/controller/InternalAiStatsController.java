package com.medicine.cloud.aichat.controller;

import com.medicine.cloud.aichat.service.AiConversationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class InternalAiStatsController {
    private final AiConversationService conversationService;

    public InternalAiStatsController(AiConversationService conversationService) {
        this.conversationService = conversationService;
    }

    @GetMapping("/internal/ai-chat/stats")
    public Map<String, Object> stats() {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("aiConversationCount", conversationService.conversationCount());
        return result;
    }
}
