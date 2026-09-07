package com.medicine.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.medicine.client.ai.AgentClient;
import com.medicine.common.constant.AiConversationConstant;
import com.medicine.common.exception.BusinessException;
import com.medicine.common.utils.JsonUtils;
import com.medicine.mapper.AiConversationMapper;
import com.medicine.pojo.agent.client.AgentRecentMessage;
import com.medicine.pojo.agent.client.AgentReply;
import com.medicine.pojo.agent.client.AgentRunRequest;
import com.medicine.pojo.agent.client.AgentRunResponse;
import com.medicine.pojo.agent.dto.AiConversationCreateDTO;
import com.medicine.pojo.agent.dto.AiMessageSendDTO;
import com.medicine.pojo.agent.entity.AiConversation;
import com.medicine.pojo.agent.entity.AiMessage;
import com.medicine.pojo.agent.vo.AiChatResponseVO;
import com.medicine.pojo.agent.vo.AiConversationVO;
import com.medicine.pojo.agent.vo.AiMessagePageVO;
import com.medicine.pojo.agent.vo.AiMessageVO;
import com.medicine.pojo.vo.PageVO;
import com.medicine.service.AiConversationService;
import com.medicine.service.AiMessageService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class AiConversationServiceImpl extends ServiceImpl<AiConversationMapper, AiConversation> implements AiConversationService {

    private final AgentClient agentClient;
    private final AiMessageService aiMessageService;
    private final JsonUtils jsonUtils;

    public AiConversationServiceImpl(AgentClient agentClient,
                                     AiMessageService aiMessageService,
                                     JsonUtils jsonUtils) {
        this.agentClient = agentClient;
        this.aiMessageService = aiMessageService;
        this.jsonUtils = jsonUtils;
    }

    /**
     * 初次创建AiConversation
     * @param userId
     * @param aiConversationCreateDTO
     * @return
     */
    @Override
    public AiConversationVO createAiConversation(Long userId, AiConversationCreateDTO aiConversationCreateDTO){

        // 如果前端没有传title？如果没有title，则默认起名：新对话
        String title =
                StringUtils.hasText(aiConversationCreateDTO.getTitle()) ? aiConversationCreateDTO.getTitle().trim() : "新对话";

        // 构建ai会话对象并保存
        AiConversation aiConversation = AiConversation.builder()
                .conversationNo(generateConversationNo())
                .title(title)
                .userId(userId)
                .status("ACTIVE")
                .riskLevel(null)
                .modelName(null)
                .lastMessageTime(null)
                .createTime(LocalDateTime.now())
                .updateTime(LocalDateTime.now())
                .build();

        if(!save(aiConversation)){
            throw new BusinessException(
                    "AI_CONVERSATION_CREATE_FAILED",
                    AiConversationConstant.AI_CONVERSATION_CREATE_FAILED
            );
        }
        return toConversationVO(aiConversation);
    }

    /**
     * 获取当前用户会话列表
     * @return
     */
    @Override
    public PageVO<AiConversationVO> queryConversationList(long current, long size, Long userId){

        // 确保分页参数安全
        long safeCurrent = Math.max(current, 1);
        long safeSize = Math.min(Math.max(size, 1), 100);

        // 查询条件：当前用户id以及未删除的会话
        LambdaQueryWrapper<AiConversation> wrapper = Wrappers.lambdaQuery();
        wrapper.eq(AiConversation::getUserId, userId);
        wrapper.in(AiConversation::getStatus,AiConversationConstant.AI_STATUS_ACTIVE, AiConversationConstant.AI_STATUS_CLOSED);
        wrapper.orderByDesc(AiConversation::getLastMessageTime);
        wrapper.orderByDesc(AiConversation::getId);

        // 设置分页条件，并从数据库中获取分页过的数据
        IPage<AiConversation> AiConversationPage = page(new Page<>(safeCurrent, safeSize), wrapper);

        // 将分页过的数据转成vo
        List<AiConversationVO> records = AiConversationPage.getRecords().stream()
                .map(this::toConversationVO)
                .collect(Collectors.toList());

        return PageVO.<AiConversationVO>builder()
                .current(AiConversationPage.getCurrent())
                .size(AiConversationPage.getSize())
                .total(AiConversationPage.getTotal())
                .pages(AiConversationPage.getPages())
                .records(records)
                .build();
    }

    /**
     * 根据id查询会话详情
     * @param conversationId
     * @param userId
     * @return
     */
    @Override
    public AiConversationVO queryConversation(Long conversationId, Long userId){
        return toConversationVO(queryOneConversationByUCId(conversationId, userId, 0));
    }

    /**
     * 查询会话中的历史信息，主要用于展示
     * @param userId 当前用户id
     * @param conversationId 当前会话id
     * @param beforeId
     * @param size
     * @return
     */
    @Override
    public AiMessagePageVO queryRecentMessages(Long userId, Long conversationId, Long beforeId, int size) {

        // 校验会话归属，判断这个会话是不是该用户的？
        queryOneConversationByUCId(conversationId, userId, 0);

        // 确保size合法
        int safeSize = Math.min(Math.max(size, 1), 100);

        // 多查一条，用于判断是否还有更早的消息
        List<AiMessage> messages =
                aiMessageService.listRecentMessagesVisible(
                        conversationId,
                        beforeId,
                        safeSize + 1
                );

        // 由于多查了一条，如果messages包含的消息条数大于参数，说明会话中的所有消息已经超过了一次能请求到的消息数
        boolean hasMore = messages.size() > safeSize;

        // 当前 Service 已经把结果反转为正序，因此额外的最旧消息在下标 0
        if (hasMore) {
            messages.remove(0);
        }

        // 将aimessages集合中的所有ai消息对象转换成对应vo
        List<AiMessageVO> records = messages.stream()
                .map(this::toAiMessageVO)
                .collect(Collectors.toList());

        // 记录是否有更早的信息给前端
        Long nextBeforeId = records.isEmpty()
                ? null
                : records.get(0).getId();

        return AiMessagePageVO.builder()
                .records(records)
                .hasMore(hasMore)
                .nextBeforeId(nextBeforeId)
                .build();
    }


    /**
     * 关闭会话，主要是关闭还在ACTIVE的会话，如果关闭的是CLOSED也能成功
     * @param userId
     * @param conversationId
     * @return
     */
    @Override
    public void closeConversation(Long userId, Long conversationId) {

        // 直接更新会话状态
        boolean update = lambdaUpdate()
                .eq(AiConversation::getId, conversationId)
                .eq(AiConversation::getUserId, userId)
                .in(AiConversation::getStatus, "ACTIVE", "CLOSED")
                .set(AiConversation::getStatus, "CLOSED")
                .set(AiConversation::getUpdateTime, LocalDateTime.now())
                .update();

        if (!update) {
            throw new BusinessException(
                    "AI_CONVERSATION_CLOSE_FAILED",
                    "关闭会话失败"
            );
        }

    }


    /**
     * 逻辑删除会话
     * @param userId
     * @param conversationId
     * @return
     */
    @Override
    public void removeConversation(Long userId, Long conversationId){

        boolean updated = lambdaUpdate()
                .eq(AiConversation::getUserId, userId)
                .eq(AiConversation::getId, conversationId)
                .in(AiConversation::getStatus, AiConversationConstant.AI_STATUS_ACTIVE, AiConversationConstant.AI_STATUS_CLOSED)
                .set(AiConversation::getStatus, AiConversationConstant.AI_STATUS_DELETED)
                .set(AiConversation::getUpdateTime, LocalDateTime.now())
                .update();

        if(!updated){
            throw new BusinessException(
                    "AI_CONVERSATION_DELETE_FAILED",
                    "删除会话失败"
            );
        }

    }


    /**
     * 开始与agent对话，发送信息
     * @return
     */
    @Override
    public AiChatResponseVO sendMessageToAgent(Long userId, Long conversationId, AiMessageSendDTO aiMessageSendDTO) {

        // 字符串规范化
        String requestId = aiMessageSendDTO.getRequestId().trim();
        String message = aiMessageSendDTO.getMessage().trim();

        // 校验会话归属
        queryOneConversationByUCId(conversationId, userId, 1);

        /*
         查询真实历史信息列表，充当记忆上下文
         有种情况可能是，用户发的aiMessage可能已经存到了数据库里，但是调用agent失败了
         前端再次发出请求到这个方法中，正常进行，下面的历史信息列表可能包含了用户之前发的aiMessage
         所以在获取历史列表时，需要排除当前requestId
         */
        List<AiMessage> aiMessageList = aiMessageService.listRecentContextMessages(conversationId, requestId);

        // 将AiMessage批量转换成AgentRecentMessage，AgentRecentMessage中只有role和message两个属性
        List<AgentRecentMessage> agentRecentMessageList = aiMessageList.stream()
                .map(this::toAgentRecentMessage)
                .collect(Collectors.toList());

        /*
         * requestId 对应一轮回答，同一轮中的 USER 消息和 ASSISTANT 消息共用一个 requestId
         * 两种意外情况处理：
         * 1.后端完成请求但是前端没收到的情况，如果查到了ai已经回答过了，则直接返回回答结果，不再调用agent
         * 2.后端未成功完成请求，user请求已存在，就直接拿user请求调用
          */
        AiMessage existingUser =
                aiMessageService.lambdaQuery()
                        .eq(AiMessage::getConversationId, conversationId)
                        .eq(AiMessage::getRequestId, requestId)
                        .eq(AiMessage::getRole, "USER")
                        .one();

        /*
         如果没有找到ai回复，但是已存在已保存的用户请求，下面是若不存在，则保存用户发的信息，之后再调用agent
         */
        if (existingUser == null){
            // 保存当前用户发的信息
            AiMessage userMessage = AiMessage.builder()
                    .conversationId(conversationId)
                    .requestId(requestId)
                    .role("USER")
                    .content(message)
                    .safetyStatus("PASS")
                    .createTime(LocalDateTime.now())
                    .build();

            if (!aiMessageService.save(userMessage)) {
                throw new BusinessException(
                        "AI_USER_MESSAGE_SAVE_FAILED",
                        "保存用户消息失败"
                );
            }
        }
        // 如果用户信息存在，但前端没收到，重复发送的请求内容与之前收到的不一致！抛出异常！
        if (existingUser != null
                && !message.equals(existingUser.getContent())) {
            throw new BusinessException(
                    "AI_REQUEST_CONFLICT",
                    "相同 requestId 不能发送不同的消息"
            );
        }


        // 内容冲突检查应放在返回已有回答之前
        AiMessage existingAssistant =
                aiMessageService.lambdaQuery()
                        .eq(AiMessage::getConversationId, conversationId)
                        .eq(AiMessage::getRequestId, requestId)
                        .eq(AiMessage::getRole, "ASSISTANT")
                        .one();

        // 如果当前requestId真的已经存在了ai回复，那就直接返回给前端，不再调用agent
        if(existingAssistant != null){
            AiMessageVO aiMessageVO = new AiMessageVO();
            BeanUtils.copyProperties(existingAssistant, aiMessageVO);

            AiChatResponseVO aiChatResponseVO = AiChatResponseVO.builder()
                    .requestId(requestId)
                    .conversationId(conversationId)
                    .assistantMessage(aiMessageVO)
                    .build();

            aiChatResponseVO.setAssistantMessage(aiMessageVO);

            return aiChatResponseVO;
        }

        // 上述健壮性检查过后，构造agent调用请求，放入当前问题（请求信息）和历史信息列表（上下文记忆）
        AgentRunRequest agentRunRequest = AgentRunRequest.builder()
                .requestId(requestId)
                .conversationId(conversationId)
                .message(message)
                .recentMessages(agentRecentMessageList)
                .build();

        // 拿到agent的响应
        AgentRunResponse agentRunResponse = agentClient.run(agentRunRequest);


        // 响应异常处理
        if (agentRunResponse == null || agentRunResponse.getResult() == null) {
            throw new BusinessException(
                    "AI_RESPONSE_INVALID",
                    "AI 服务返回的数据不完整"
            );
        }
        if (!requestId.equals(agentRunResponse.getRequestId())
                || !conversationId.equals(agentRunResponse.getConversationId())) {
            throw new BusinessException(
                    "AI_RESPONSE_MISMATCH",
                    "AI 服务返回的会话编号不一致"
            );
        }

        // 拿到响应的关键内容，并将agent的回答保存到数据库中
        AgentReply reply = agentRunResponse.getResult();

        AiMessage assistantMessage =
                AiMessage.builder()
                        .conversationId(conversationId)
                        .requestId(requestId)
                        .role("ASSISTANT")
                        .content(reply.getAnswer())
                        .structuredContent(jsonUtils.objToJsonNode(reply))
                        .safetyStatus("PASS")
                        .createTime(LocalDateTime.now())
                        .build();

        if (!aiMessageService.save(assistantMessage)) {
            throw new BusinessException(
                    "AI_ASSISTANT_MESSAGE_SAVE_FAILED",
                    "保存 AI 回答失败"
            );
        }

        // 更新会话时间
        lambdaUpdate()
                .eq(AiConversation::getId, conversationId)
                .eq(AiConversation::getUserId, userId)
                .set(AiConversation::getRiskLevel, reply.getRiskLevel())
                .set(AiConversation::getModelName, agentRunResponse.getMode())
                .set(AiConversation::getLastMessageTime, LocalDateTime.now())
                .set(AiConversation::getUpdateTime, LocalDateTime.now())
                .update();

        // 将agent返回的消息转换成给前端的数据结构
        AiMessageVO assistantMessageVO = toAiMessageVO(assistantMessage);

        return AiChatResponseVO.builder()
                .requestId(aiMessageSendDTO.getRequestId())
                .conversationId(conversationId)
                .assistantMessage(assistantMessageVO)
                .build();
    }

    /**
     * 根据会话与用户id查询会话
     * @param conversationId
     * @param userId
     * @param type 为 1 表示只查ACTIVE状态的会话，为 0 表示ACTIVE和CLOSED两个状态的都查
     * @return
     */
    private AiConversation queryOneConversationByUCId(
            Long conversationId,
            Long userId,
            int type) {

        AiConversation conversation = lambdaQuery()
                .eq(AiConversation::getId, conversationId)
                .eq(AiConversation::getUserId, userId)
                .ne(AiConversation::getStatus, "DELETED")
                .one();

        if (conversation == null) {
            throw new BusinessException(
                    "AI_CONVERSATION_NOT_FOUND",
                    "会话不存在或不可访问"
            );
        }

        if(type == 1){
            if (!"ACTIVE".equals(conversation.getStatus())) {
                throw new BusinessException(
                        "AI_CONVERSATION_CLOSED",
                        "当前会话已经关闭"
                );
            }
        }
        return conversation;
    }

    /**
     * 自动生成会话id
     * @return
     */
    private String generateConversationNo(){
        return UUID.randomUUID().toString();
    }


    /**
     * toVO
     * @param aiConversation
     * @return
     */
    private AiConversationVO toConversationVO(AiConversation aiConversation){
        AiConversationVO aiConversationVO = new AiConversationVO();
        BeanUtils.copyProperties(aiConversation, aiConversationVO);
        return aiConversationVO;
    }

    /**
     * 手动转换历史信息，因为python那边角色数据USER, ASSISTANT只接收小写
     */
    private AgentRecentMessage toAgentRecentMessage(AiMessage aiMessage){
        AgentRecentMessage recentMessage = new AgentRecentMessage();
        recentMessage.setRole(aiMessage.getRole().toLowerCase());
        recentMessage.setContent(aiMessage.getContent());

        return recentMessage;
    }

    private AiMessageVO toAiMessageVO(AiMessage aiMessage){
        AiMessageVO aiMessageVO = new AiMessageVO();
        BeanUtils.copyProperties(aiMessage, aiMessageVO);
        return aiMessageVO;
    }

}
