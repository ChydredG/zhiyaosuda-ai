package com.medicine.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.medicine.pojo.agent.dto.AiConversationCreateDTO;
import com.medicine.pojo.agent.dto.AiMessageSendDTO;
import com.medicine.pojo.agent.entity.AiConversation;
import com.medicine.pojo.agent.entity.AiMessage;
import com.medicine.pojo.agent.vo.AiChatResponseVO;
import com.medicine.pojo.agent.vo.AiConversationVO;
import com.medicine.pojo.agent.vo.AiMessagePageVO;
import com.medicine.pojo.vo.PageVO;

public interface AiConversationService extends IService<AiConversation> {
    AiConversationVO createAiConversation(Long userId, AiConversationCreateDTO aiConversationCreateDTO);

    PageVO<AiConversationVO> queryConversationList(long current, long size, Long userId);

    AiConversationVO queryConversation(Long conversationId, Long userId);

    AiMessagePageVO queryRecentMessages(Long userId, Long conversationId, Long beforeId, int size);

    void closeConversation(Long userId, Long conversationId);

    void removeConversation(Long userId, Long conversationId);

    AiChatResponseVO sendMessageToAgent(Long userId, Long conversationId, AiMessageSendDTO aiMessageSendDTO);
}
