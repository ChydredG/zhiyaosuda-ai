package com.medicine.pojo.vo;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiMessageVO {
    private Long id;
    private Long conversationId;
    private String role;
    private String content;
    private JsonNode structuredContent;
    private Integer inputTokens;
    private Integer outputTokens;
    private Long latencyMs;
    private String safetyStatus;
    private String errorCode;
    private LocalDateTime createTime;
}
