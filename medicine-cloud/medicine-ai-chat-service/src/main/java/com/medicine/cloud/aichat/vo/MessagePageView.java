package com.medicine.cloud.aichat.vo;

import lombok.Data;

import java.util.List;

@Data
public class MessagePageView {
    private List<MessageView> records;
    private boolean hasMore;
    private Long nextBeforeId;
    private List<PendingTaskView> pendingTasks;
}
