package com.medicine.pojo.dto;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiMessageDTO {
    private Long conversationId;
    private String role;
    private String content;
    private JsonNode structuredContent;
    private Integer inputTokens;
    private Integer outputTokens;
    private Long latencyMs;
    private String safetyStatus;
    private String errorCode;
}
