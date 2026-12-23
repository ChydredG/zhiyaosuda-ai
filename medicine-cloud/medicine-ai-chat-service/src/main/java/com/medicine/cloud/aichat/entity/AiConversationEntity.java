package com.medicine.cloud.aichat.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.ToString;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.time.LocalDateTime;

@Data
@TableName("ai_conversation")
public class AiConversationEntity {
    @TableId(value = "id", type = IdType.AUTO)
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
    private Integer deleted;
    private Integer version;
    @JsonIgnore
    @ToString.Exclude
    private String contextJson;
    @JsonIgnore @ToString.Exclude
    private String activeRequestId;
    @JsonIgnore @ToString.Exclude
    private String executionId;
    @JsonIgnore @ToString.Exclude
    private String pendingTasks;
    @JsonIgnore
    private String receptionState;
}
