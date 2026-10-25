package com.medicine.cloud.aichat.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medicine.cloud.aichat.client.AgentClient;
import com.medicine.cloud.aichat.entity.AiConversationEntity;
import com.medicine.cloud.aichat.entity.AiMessageEntity;
import com.medicine.cloud.aichat.mapper.AiConversationMapper;
import com.medicine.cloud.aichat.mapper.AiMessageMapper;
import com.medicine.cloud.aichat.vo.ConversationView;
import com.medicine.cloud.aichat.vo.MessagePageView;
import com.medicine.cloud.aichat.vo.MessageView;
import com.medicine.cloud.aichat.vo.SendMessageView;
import com.medicine.cloud.common.api.PageResult;
import com.medicine.cloud.common.exception.BusinessException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class AiConversationService {
    private final AiConversationMapper conversationMapper;
    private final AiMessageMapper messageMapper;
    private final AgentClient agentClient;
    private final AiMessagePersistenceService persistenceService;
    private final ObjectMapper objectMapper;

    public AiConversationService(AiConversationMapper conversationMapper, AiMessageMapper messageMapper,
                                 AgentClient agentClient, AiMessagePersistenceService persistenceService,
                                 ObjectMapper objectMapper) {
        this.conversationMapper = conversationMapper;
        this.messageMapper = messageMapper;
        this.agentClient = agentClient;
        this.persistenceService = persistenceService;
        this.objectMapper = objectMapper;
    }

    public ConversationView create(Long userId, String title) {
        AiConversationEntity conversation = new AiConversationEntity();
        conversation.setConversationNo("AI-" + UUID.randomUUID().toString().replace("-", ""));
        conversation.setUserId(userId);
        conversation.setTitle(title == null || title.trim().isEmpty() ? "新对话" : title.trim());
        conversation.setStatus("ACTIVE");
        conversation.setLastMessageTime(LocalDateTime.now());
        conversationMapper.insert(conversation);
        return conversation(userId, conversation.getId());
    }

    public PageResult<ConversationView> list(Long userId, int current, int size) {
        int pageCurrent = Math.max(current, 1);
        int pageSize = Math.min(Math.max(size, 1), 100);
        List<ConversationView> records = new ArrayList<ConversationView>();
        for (AiConversationEntity entity : conversationMapper.selectPage(
                userId, (pageCurrent - 1) * pageSize, pageSize)) {
            records.add(toView(entity));
        }
        return new PageResult<ConversationView>(pageCurrent, pageSize,
                conversationMapper.countByUserId(userId), records);
    }

    public ConversationView conversation(Long userId, Long conversationId) {
        return toView(ownedConversation(userId, conversationId));
    }

    public MessagePageView messages(Long userId, Long conversationId, Long beforeId, int size) {
        ownedConversation(userId, conversationId);
        int limit = Math.min(Math.max(size, 1), 100);
        List<AiMessageEntity> rows = messageMapper.selectPage(conversationId, beforeId, limit + 1);
        boolean hasMore = rows.size() > limit;
        if (hasMore) rows.remove(rows.size() - 1);
        Collections.reverse(rows);
        List<MessageView> records = new ArrayList<MessageView>();
        for (AiMessageEntity row : rows) records.add(toView(row));
        MessagePageView page = new MessagePageView();
        page.setRecords(records);
        page.setHasMore(hasMore);
        page.setNextBeforeId(hasMore && !rows.isEmpty() ? rows.get(0).getId() : null);
        return page;
    }

    public SendMessageView send(Long userId, Long conversationId, String requestId, String content) {
        if (requestId == null || requestId.trim().isEmpty() || requestId.length() > 64) {
            throw new BusinessException("AI_REQUEST_ID_INVALID", "requestId 不能为空且不能超过 64 个字符");
        }
        if (content == null || content.trim().isEmpty() || content.trim().length() > 2000) {
            throw new BusinessException("AI_MESSAGE_INVALID", "消息不能为空且不能超过 2000 个字符");
        }
        content = content.trim();
        AiConversationEntity conversation = ownedConversation(userId, conversationId);
        if (!"ACTIVE".equals(conversation.getStatus())) {
            throw new BusinessException("CONVERSATION_CLOSED", "会话已关闭");
        }
        List<AiMessageEntity> old = messageMapper.selectRound(conversationId, requestId);
        if (!old.isEmpty()) {
            if (!content.equals(old.get(0).getContent())) {
                throw new BusinessException("REQUEST_ID_CONFLICT", "相同 requestId 不能提交不同内容");
            }
            if (old.size() > 1) return response(old.get(1), requestId, conversation);
        }

        List<AiMessageEntity> history = messageMapper.selectRecent(conversationId, 20);
        List<Map<String, Object>> recent = new ArrayList<Map<String, Object>>();
        for (int i = history.size() - 1; i >= 0; i--) {
            Map<String, Object> item = new LinkedHashMap<String, Object>();
            item.put("role", history.get(i).getRole());
            item.put("content", history.get(i).getContent());
            recent.add(item);
        }
        Map<String, Object> request = new LinkedHashMap<String, Object>();
        request.put("requestId", requestId);
        request.put("conversationId", conversationId);
        request.put("message", content);
        request.put("recentMessages", recent);
        Map<String, Object> agentResponse = agentClient.run(request);
        if (!requestId.equals(String.valueOf(agentResponse.get("requestId")))
                || !conversationId.equals(number(agentResponse.get("conversationId")))) {
            throw new BusinessException("AGENT_RESPONSE_INVALID", "AI 服务响应与当前请求不匹配");
        }
        MessageView assistant = persistenceService.saveRound(
                conversationId, requestId, content, agentResponse);
        Map<String, Object> result = map(agentResponse.get("result"));
        SendMessageView response = new SendMessageView();
        response.setRequestId(requestId);
        response.setConversationId(conversationId);
        response.setConversationTitle(string(result.get("conversationTitle")));
        response.setAssistantMessage(assistant);
        return response;
    }

    public void close(Long userId, Long id) {
        ownedConversation(userId, id);
        conversationMapper.updateStatus(userId, id, "CLOSED");
    }

    public void delete(Long userId, Long id) {
        ownedConversation(userId, id);
        conversationMapper.softDeleteOwned(userId, id);
    }

    public long conversationCount() {
        return conversationMapper.countActiveRecords();
    }

    private AiConversationEntity ownedConversation(Long userId, Long conversationId) {
        AiConversationEntity conversation = conversationMapper.selectOwned(userId, conversationId);
        if (conversation == null) throw new BusinessException("CONVERSATION_NOT_FOUND", "会话不存在");
        return conversation;
    }

    private SendMessageView response(AiMessageEntity assistant, String requestId,
                                     AiConversationEntity conversation) {
        SendMessageView result = new SendMessageView();
        result.setRequestId(requestId);
        result.setConversationId(conversation.getId());
        result.setConversationTitle(conversation.getTitle());
        result.setAssistantMessage(toView(assistant));
        return result;
    }

    private ConversationView toView(AiConversationEntity entity) {
        ConversationView view = new ConversationView();
        view.setId(entity.getId());
        view.setConversationNo(entity.getConversationNo());
        view.setUserId(entity.getUserId());
        view.setTitle(entity.getTitle());
        view.setStatus(entity.getStatus());
        view.setRiskLevel(entity.getRiskLevel());
        view.setModelName(entity.getModelName());
        view.setLastMessageTime(entity.getLastMessageTime());
        view.setCreateTime(entity.getCreateTime());
        view.setUpdateTime(entity.getUpdateTime());
        return view;
    }

    private MessageView toView(AiMessageEntity entity) {
        MessageView view = new MessageView();
        view.setId(entity.getId());
        view.setConversationId(entity.getConversationId());
        view.setRequestId(entity.getRequestId());
        view.setRole(entity.getRole());
        view.setContent(entity.getContent());
        view.setStructuredContent(jsonObject(entity.getStructuredContent()));
        view.setInputTokens(entity.getInputTokens());
        view.setOutputTokens(entity.getOutputTokens());
        view.setLatencyMs(entity.getLatencyMs());
        view.setSafetyStatus(entity.getSafetyStatus());
        view.setErrorCode(entity.getErrorCode());
        view.setModelName(entity.getModelName());
        view.setPromptVersion(entity.getPromptVersion());
        view.setCreateTime(entity.getCreateTime());
        return view;
    }

    private Map<String, Object> jsonObject(String value) {
        if (value == null) return null;
        try {
            return objectMapper.readValue(value, new TypeReference<Map<String, Object>>() { });
        } catch (Exception exception) {
            return new LinkedHashMap<String, Object>();
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> map(Object value) {
        return (Map<String, Object>) value;
    }

    private String string(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private Long number(Object value) {
        return value instanceof Number ? ((Number) value).longValue() : Long.valueOf(String.valueOf(value));
    }
}
