package com.medicine.cloud.aichat.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("ai_message")
public class AiMessageEntity {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private Long conversationId;
    private String requestId;
    private String sourceTaskId;
    private String role;
    private String content;
    private String structuredContent;
    private Integer inputTokens;
    private Integer outputTokens;
    private Long latencyMs;
    private String safetyStatus;
    private String errorCode;
    private String modelName;
    private String promptVersion;
    private LocalDateTime createTime;
}
