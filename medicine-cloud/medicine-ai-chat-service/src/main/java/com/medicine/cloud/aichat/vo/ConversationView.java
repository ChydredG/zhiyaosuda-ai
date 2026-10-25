package com.medicine.cloud.aichat.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ConversationView {
    private Long id;
    private String conversationNo;
    private Long userId;
    private String title;
    private String status;
    private String riskLevel;
    private String modelName;
    private LocalDateTime lastMessageTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
