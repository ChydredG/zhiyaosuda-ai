package com.medicine.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.medicine.common.exception.BusinessException;
import com.medicine.common.utils.JsonUtils;
import com.medicine.mapper.AiConversationMapper;
import com.medicine.pojo.agent.message.client.AgentReply;
import com.medicine.pojo.agent.message.client.AgentRunResponse;
import com.medicine.pojo.agent.message.entity.AiConversation;
import com.medicine.pojo.agent.message.entity.AiMessage;
import com.medicine.service.AiMessageService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 保存一轮已经成功完成的 AI 对话。
 *
 * 这个类单独作为 Spring Bean，是为了让 @Transactional 能通过 Spring 代理生效。
 * Agent HTTP 调用发生在事务之外，避免模型响应较慢时长期占用数据库事务。
 */
@Service
public class AiConversationMessagePersistenceService {

    private final AiMessageService aiMessageService;
    private final AiConversationMapper aiConversationMapper;
    private final JsonUtils jsonUtils;

    public AiConversationMessagePersistenceService(AiMessageService aiMessageService,
                                                   AiConversationMapper aiConversationMapper,
                                                   JsonUtils jsonUtils) {
        this.aiMessageService = aiMessageService;
        this.aiConversationMapper = aiConversationMapper;
        this.jsonUtils = jsonUtils;
    }

    /**
     * 在一个短事务中保存 USER、ASSISTANT 并更新会话。
     * 任意一步失败都会整体回滚，不会留下半轮消息。
     *
     * @param saveUserMessage false 表示数据库中已有旧版流程留下的 USER 消息，
     *                        此时只补充 ASSISTANT，兼容已有数据。
     */
    @Transactional
    public AiMessage saveCompletedRound(Long userId,
                                        Long conversationId,
                                        String requestId,
                                        String userContent,
                                        boolean saveUserMessage,
                                        AgentRunResponse response,
                                        String conversationTitle) {
        LocalDateTime now = LocalDateTime.now();
        AgentReply reply = response.getResult();

        if (saveUserMessage) {
            AiMessage userMessage = AiMessage.builder()
                    .conversationId(conversationId)
                    .requestId(requestId)
                    .role("USER")
                    .content(userContent)
                    .safetyStatus("PASS")
                    .createTime(now)
                    .build();

            if (!aiMessageService.save(userMessage)) {
                throw new BusinessException(
                        "AI_USER_MESSAGE_SAVE_FAILED",
                        "保存用户消息失败"
                );
            }
        }

        AiMessage assistantMessage = AiMessage.builder()
                .conversationId(conversationId)
                .requestId(requestId)
                .role("ASSISTANT")
                .content(reply.getAnswer())
                .structuredContent(jsonUtils.objToJsonNode(reply))
                .safetyStatus("PASS")
                .createTime(now)
                .build();

        if (!aiMessageService.save(assistantMessage)) {
            throw new BusinessException(
                    "AI_ASSISTANT_MESSAGE_SAVE_FAILED",
                    "保存 AI 回答失败"
            );
        }

        int updated = aiConversationMapper.update(
                null,
                Wrappers.<AiConversation>lambdaUpdate()
                        .eq(AiConversation::getId, conversationId)
                        .eq(AiConversation::getUserId, userId)
                        .set(conversationTitle != null, AiConversation::getTitle, conversationTitle)
                        .set(AiConversation::getRiskLevel, reply.getRiskLevel())
                        .set(AiConversation::getModelName, response.getMode())
                        .set(AiConversation::getLastMessageTime, now)
                        .set(AiConversation::getUpdateTime, now)
        );

        if (updated != 1) {
            throw new BusinessException(
                    "AI_CONVERSATION_UPDATE_FAILED",
                    "更新 AI 会话失败"
            );
        }

        return assistantMessage;
    }
}
