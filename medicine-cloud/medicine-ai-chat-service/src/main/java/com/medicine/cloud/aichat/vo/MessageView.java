package com.medicine.cloud.aichat.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

@Data
public class MessageView {
    private Long id;
    private Long conversationId;
    private String requestId;
    private String role;
    private String content;
    private Map<String, Object> structuredContent;
    private Integer inputTokens;
    private Integer outputTokens;
    private Long latencyMs;
    private String safetyStatus;
    private String errorCode;
    private String modelName;
    private String promptVersion;
    private LocalDateTime createTime;
}
