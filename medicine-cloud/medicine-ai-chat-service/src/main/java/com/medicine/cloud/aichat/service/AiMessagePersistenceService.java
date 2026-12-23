package com.medicine.cloud.aichat.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medicine.cloud.aichat.entity.AiMessageEntity;
import com.medicine.cloud.aichat.entity.AiConversationEntity;
import com.medicine.cloud.aichat.mapper.AiConversationMapper;
import com.medicine.cloud.aichat.mapper.AiMessageMapper;
import com.medicine.cloud.aichat.vo.MessageView;
import com.medicine.cloud.common.exception.BusinessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class AiMessagePersistenceService {
    private final AiMessageMapper messageMapper;
    private final AiConversationMapper conversationMapper;
    private final ObjectMapper objectMapper;

    public AiMessagePersistenceService(AiMessageMapper messageMapper,
                                       AiConversationMapper conversationMapper,
                                       ObjectMapper objectMapper) {
        this.messageMapper = messageMapper;
        this.conversationMapper = conversationMapper;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public boolean cancel(Long conversationId, Long userId, int version, String requestId, String executionId) {
        if (conversationMapper.cancel(conversationId, userId, version, requestId, executionId) != 1) return false;
        if (conversationMapper.recordCancellation(conversationId, requestId, version, executionId) != 1) {
            throw new IllegalStateException("Cancellation record missing");
        }
        return true;
    }

    @Transactional
    public MessageView saveUrgent(Long id, Long user, String request, String content, String taskId) {
        AiConversationEntity current = conversationMapper.lockActive(id);
        if (current == null || !user.equals(current.getUserId()) || !messageMapper.selectRound(id, request).isEmpty()
                || conversationMapper.cancelledVersion(id, request) != null)
            throw new BusinessException("ROUND_CHANGED", ReplyPolicy.URGENT_TEXT);
        int version = current.getVersion();
        if (current.getExecutionId() != null) {
            if (request.equals(current.getActiveRequestId())
                    || !cancel(id, user, version, current.getActiveRequestId(), current.getExecutionId()))
                throw new BusinessException("ROUND_CHANGED", ReplyPolicy.URGENT_TEXT);
            version++;
        }
        String execution = java.util.UUID.randomUUID().toString().replace("-", "");
        if (conversationMapper.claim(id, user, version, request, execution) != 1)
            throw new BusinessException("ROUND_CHANGED", ReplyPolicy.URGENT_TEXT);
        return saveRound(id, user, version + 1, request, content, ReplyPolicy.urgentReply(), null, null, taskId);
    }

    @Transactional
    public MessageView saveRound(Long conversationId, Long userId, int version,
                                 String requestId, String userContent, ReplyPolicy.VerifiedReply reply,
                                 String contextJson, String tasks, String sourceTaskId) {
        Map<String, Object> result = reply.result;
        // 先取得会话行并确认执行权。插入任一消息失败会回滚整个事务。
        int updated = conversationMapper.updateAfterRound(conversationId, userId, version,
                string(result.get("conversationTitle")), string(result.get("riskLevel")), reply.mode, contextJson, tasks);
        if (updated != 1) {
            throw new BusinessException("ROUND_EXPIRED", "会话状态已改变或本轮已过期，请刷新后重试");
        }

        AiMessageEntity userMessage = new AiMessageEntity();
        userMessage.setConversationId(conversationId);
        userMessage.setRequestId(requestId);
        userMessage.setSourceTaskId(sourceTaskId);
        userMessage.setRole("USER");
        userMessage.setContent(userContent);
        messageMapper.insert(userMessage);

        AiMessageEntity assistant = new AiMessageEntity();
        assistant.setConversationId(conversationId);
        assistant.setRequestId(requestId);
        assistant.setRole("ASSISTANT");
        assistant.setContent(String.valueOf(result.get("answer")));
        assistant.setStructuredContent(json(result));
        assistant.setSafetyStatus(reply.status);
        assistant.setModelName(reply.mode);
        assistant.setPromptVersion(string(result.get("promptVersion")));
        messageMapper.insert(assistant);

        return toView(messageMapper.selectById(assistant.getId()), result);
    }

    private MessageView toView(AiMessageEntity entity, Map<String, Object> structuredContent) {
        MessageView view = new MessageView();
        view.setId(entity.getId());
        view.setConversationId(entity.getConversationId());
        view.setRequestId(entity.getRequestId());
        view.setRole(entity.getRole());
        view.setContent(entity.getContent());
        view.setStructuredContent(structuredContent);
        view.setSafetyStatus(entity.getSafetyStatus());
        view.setModelName(entity.getModelName());
        view.setPromptVersion(entity.getPromptVersion());
        view.setCreateTime(entity.getCreateTime());
        return view;
    }

    private String string(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private String json(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("AI recommendation serialization failed", exception);
        }
    }
}
