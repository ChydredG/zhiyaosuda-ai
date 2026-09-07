package com.medicine.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.medicine.pojo.agent.message.entity.AiMessage;

import java.util.List;

public interface AiMessageService extends IService<AiMessage> {


    List<AiMessage> listRecentContextMessages(Long conversationId, String excludeRequestId);

    List<AiMessage> listRecentMessagesVisible(Long conversationId, Long beforeId, int limit);
}
