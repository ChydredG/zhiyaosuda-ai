package com.medicine.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.medicine.mapper.AiConversationMapper;
import com.medicine.pojo.entity.AiConversation;
import com.medicine.service.AiConversationService;
import org.springframework.stereotype.Service;

@Service
public class AiConversationServiceImpl extends ServiceImpl<AiConversationMapper, AiConversation> implements AiConversationService {
}
