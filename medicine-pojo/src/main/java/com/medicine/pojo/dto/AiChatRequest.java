package com.medicine.pojo.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

public class AiChatRequest {

    @NotBlank(message = "requestId 不能为空")
    @Size(max = 64, message = "requestId 不能超过 64 个字符")
    private String requestId;

    private Long conversationId;

    @NotBlank(message = "消息不能为空")
    @Size(max = 2000, message = "单条消息不能超过 2000 个字符")
    private String message;

    private Boolean healthProfileAuthorized;

    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

    public Long getConversationId() {
        return conversationId;
    }

    public void setConversationId(Long conversationId) {
        this.conversationId = conversationId;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Boolean getHealthProfileAuthorized() {
        return healthProfileAuthorized;
    }

    public void setHealthProfileAuthorized(Boolean healthProfileAuthorized) {
        this.healthProfileAuthorized = healthProfileAuthorized;
    }
}
