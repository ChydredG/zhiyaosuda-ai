package com.medicine.controller.user.agent;

import com.medicine.common.result.Result;
import com.medicine.interceptor.UserAuthInterceptor;
import com.medicine.pojo.agent.message.dto.AiConversationCreateDTO;
import com.medicine.pojo.agent.message.dto.AiMessageSendDTO;
import com.medicine.pojo.agent.message.vo.AiConversationVO;
import com.medicine.pojo.agent.message.vo.AiMessagePageVO;
import com.medicine.pojo.vo.PageVO;
import com.medicine.service.AiConversationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;


/**
 * Ai会话相关控制器
 */
@RestController
@RequestMapping("/api/user/agent/conversations")
public class AiConversationController{

    @Autowired
    private AiConversationService aiConversationService;

    /**
     * 当用户第一次与ai聊天时，创建ai会话
     * @param userId 从用户拦截器中获取到的用户id参数
     * @param aiConversationCreateDTO
     * @return
     */
    @PostMapping
    public Result<AiConversationVO> createAiConversation(@RequestAttribute(UserAuthInterceptor.USER_ID_ATTRIBUTE) Long userId,
                                                       @Valid @RequestBody AiConversationCreateDTO aiConversationCreateDTO){
        return Result.success(aiConversationService.createAiConversation(userId, aiConversationCreateDTO));
    }

    /**
     * 获取当前用户的会话列表
     * @param current
     * @param size
     * @param userId
     * @return 当前用户未删除的会话
     */
    @GetMapping
    public Result<PageVO<AiConversationVO>> queryConversationsList(@RequestParam(defaultValue = "1")  int current,
                                                                   @RequestParam(defaultValue = "20")  int size,
                                                                   @RequestAttribute(UserAuthInterceptor.USER_ID_ATTRIBUTE) Long userId){

        return Result.success(aiConversationService.queryConversationList(current, size, userId));
    }

    /**
     * 查询当前会话详情
     * @param conversationId
     * @param userId
     * @return
     */
    @GetMapping("/{conversationId}")
    public Result<AiConversationVO> queryConversation(@PathVariable Long conversationId,
                                    @RequestAttribute(UserAuthInterceptor.USER_ID_ATTRIBUTE) Long userId){

        return Result.success(aiConversationService.queryConversation(conversationId, userId));
    }

    /**
     * 查询历史信息，用于给前端展示历史数据
     * @param userId
     * @param conversationId
     * @param beforeId
     * @param size
     * @return
     */
    @GetMapping("/{conversationId}/messages")
    public Result<AiMessagePageVO> queryRecentMessages(@RequestAttribute(UserAuthInterceptor.USER_ID_ATTRIBUTE) Long userId,
                                                       @PathVariable Long conversationId,
                                                       @RequestParam(required = false) Long beforeId,
                                                       @RequestParam(defaultValue = "20") int size){
        return Result.success(
                aiConversationService.queryRecentMessages(userId, conversationId, beforeId, size)
        );
    }


    /**
     * 发送消息，并获取完整的回答（需要调用agent接口）
     * @param conversationId
     * @param aiMessageSendDTO
     * @return
     */
    @PostMapping("/{conversationId}/messages")
    public Result sendMessage(@RequestAttribute(UserAuthInterceptor.USER_ID_ATTRIBUTE) Long userId,
                              @PathVariable Long conversationId,
                              @Valid @RequestBody AiMessageSendDTO aiMessageSendDTO){
        return Result.success(aiConversationService.sendMessageToAgent(userId, conversationId, aiMessageSendDTO)
        );
    }

    /**
     * 关闭会话
     * @return
     */
    @PutMapping("/{conversationId}/close")
    public Result closeConversation(@RequestAttribute(UserAuthInterceptor.USER_ID_ATTRIBUTE) Long userId,
                                    @PathVariable Long conversationId){
        aiConversationService.closeConversation(userId, conversationId);
        return Result.success();
    }


    /**
     * 根据id删除会话，也可以删除关闭的会话！
     * @param conversationId
     * @return
     */
    @DeleteMapping("/{conversationId}")
    public Result removeConversation(@RequestAttribute(UserAuthInterceptor.USER_ID_ATTRIBUTE) Long userId,
                                     @PathVariable Long conversationId){
        aiConversationService.removeConversation(userId, conversationId);
        return Result.success();
    }


}
