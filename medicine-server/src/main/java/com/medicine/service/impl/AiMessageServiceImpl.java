package com.medicine.service.impl;

import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.medicine.common.properties.AgentContextProperties;
import com.medicine.mapper.AiMessageMapper;
import com.medicine.pojo.agent.message.entity.AiMessage;
import com.medicine.service.AiMessageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;

@Service
public class AiMessageServiceImpl extends ServiceImpl<AiMessageMapper, AiMessage> implements AiMessageService {

    @Autowired
    private AgentContextProperties agentContextProperties;


    /**
     * 获取历史消息列表，充当agent上下文记忆
     * @param conversationId
     * @return
     */
    @Override
    public List<AiMessage> listRecentContextMessages(Long conversationId, String excludeRequestId){

        // 根据conversationId，查询该会话下的所有user与assistant消息
        LambdaQueryChainWrapper<AiMessage> query = lambdaQuery()
                .eq(AiMessage::getConversationId, conversationId)
                .in(AiMessage::getRole, "USER", "ASSISTANT");

        // 排除当前requestId
        if (StringUtils.hasText(excludeRequestId)) {
            query.ne(AiMessage::getRequestId, excludeRequestId);
        }

        // limit合法化检查
        int limit = Math.min(
                Math.max(agentContextProperties.getLimit(), 1),
                100
        );

        List<AiMessage> messages = query
                .orderByDesc(AiMessage::getId)
                .last("LIMIT " + limit)
                .list();

        Collections.reverse(messages);
        return messages;
    }

    /**
     * 获取历史信息列表，给前端展示
     * @param conversationId
     * @param beforeId 用户往上划找历史消息，beforeId就是锚点，利用这个锚点继续查更老的历史消息
     * @param limit 前端一次展示多少条消息
     * @return
     */
    @Override
    public List<AiMessage> listRecentMessagesVisible(Long conversationId, Long beforeId, int limit){
        return getAiMessagesList(conversationId, beforeId, limit);

    }


    /**
     * 根据会话id等条件获取历史信息
     * @param conversationId 会议id
     * @param beforeId 上次查询的id
     * @param limit 限制消息条数
     * @return
     */
    private List<AiMessage> getAiMessagesList(Long conversationId, Long beforeId, int limit) {

        LambdaQueryChainWrapper<AiMessage> query =
                lambdaQuery()
                        .eq(AiMessage::getConversationId, conversationId)
                        .in(AiMessage::getRole, "USER", "ASSISTANT");

        // lt是小于的意思（less than），即aiMessage的Id小于beforeId的数据
        if (beforeId != null) {
            query.lt(AiMessage::getId, beforeId);
        }

        List<AiMessage> messages = query
                .orderByDesc(AiMessage::getId)
                .last("LIMIT " + limit)
                .list();

        Collections.reverse(messages);
        return messages;
    }

//    AiConversation conversation = lambdaQuery()
//            .eq(AiConversation::getId, conversationId)
//            .eq(AiConversation::getUserId, userId)
//            .ne(AiConversation::getStatus, "DELETED")
//            .one();



}
