package com.medicine.pojo.agent.message.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import lombok.Data;

/**
 * 前端向 Java 后端发送一条 AI 问药消息时使用的请求对象。
 * 会话 ID 取自 URL 路径，当前用户 ID 取自登录上下文，因此都不放在请求体中。
 */
@Data
public class AiMessageSendDTO {

    /** 前端为本轮发送生成的唯一编号，用于幂等处理和跨服务日志追踪。 */
    @NotBlank(message = "requestId 不能为空")
    @Size(max = 64, message = "requestId 不能超过 64 个字符")
    private String requestId;

    /** 用户本轮输入的问题文本。 */
    @NotBlank(message = "消息不能为空")
    @Size(max = 2000, message = "单条消息不能超过 2000 个字符")
    private String message;
}
