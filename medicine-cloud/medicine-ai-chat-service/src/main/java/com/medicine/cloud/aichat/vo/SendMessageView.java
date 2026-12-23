package com.medicine.cloud.aichat.vo;

import lombok.Data;

@Data
public class SendMessageView {
    private String requestId;
    private Long conversationId;
    private String conversationTitle;
    private MessageView assistantMessage;
    private java.util.List<PendingTaskView> pendingTasks;
}
