package com.medicine.cloud.aichat.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medicine.cloud.aichat.entity.AiMessageEntity;
import com.medicine.cloud.aichat.mapper.AiConversationMapper;
import com.medicine.cloud.aichat.mapper.AiMessageMapper;
import com.medicine.cloud.aichat.vo.MessageView;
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
    public MessageView saveRound(Long conversationId, String requestId, String userContent,
                                 Map<String, Object> agentResponse) {
        Map<String, Object> result = map(agentResponse.get("result"));

        AiMessageEntity userMessage = new AiMessageEntity();
        userMessage.setConversationId(conversationId);
        userMessage.setRequestId(requestId);
        userMessage.setRole("USER");
        userMessage.setContent(userContent);
        messageMapper.insert(userMessage);

        AiMessageEntity assistant = new AiMessageEntity();
        assistant.setConversationId(conversationId);
        assistant.setRequestId(requestId);
        assistant.setRole("ASSISTANT");
        assistant.setContent(String.valueOf(result.get("answer")));
        assistant.setStructuredContent(json(result));
        assistant.setSafetyStatus("PASS");
        assistant.setModelName(string(agentResponse.get("mode")));
        assistant.setPromptVersion(string(result.get("promptVersion")));
        messageMapper.insert(assistant);

        String title = string(result.get("conversationTitle"));
        conversationMapper.updateAfterRound(conversationId, title,
                string(result.get("riskLevel")), string(agentResponse.get("mode")));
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

    @SuppressWarnings("unchecked")
    private Map<String, Object> map(Object value) {
        return (Map<String, Object>) value;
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
