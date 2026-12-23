package com.medicine.cloud.aichat.controller;

import com.medicine.cloud.aichat.dto.CreateConversationCommand;
import com.medicine.cloud.aichat.service.AiConversationService;
import com.medicine.cloud.aichat.vo.ConversationView;
import com.medicine.cloud.aichat.vo.MessagePageView;
import com.medicine.cloud.aichat.vo.SendMessageView;
import com.medicine.cloud.aichat.vo.PendingTaskView;
import com.medicine.cloud.common.api.Result;
import com.medicine.cloud.common.api.PageResult;
import com.medicine.cloud.common.security.SecurityHeaders;
import com.medicine.cloud.common.security.TrustedRequest;
import com.medicine.cloud.common.exception.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;

@RestController
@RequestMapping("/api/user/agent/conversations")
public class AiConversationController {
    private static final Logger LOGGER = LoggerFactory.getLogger(AiConversationController.class);
    private final AiConversationService service;
    private final TaskExecutor streamExecutor;

    public AiConversationController(AiConversationService service,
                                    @Qualifier("aiStreamExecutor") TaskExecutor streamExecutor) {
        this.service = service;
        this.streamExecutor = streamExecutor;
    }

    @PostMapping
    public Result<ConversationView> create(@RequestHeader(SecurityHeaders.USER_ID) String id,
                                           @RequestBody(required = false) CreateConversationCommand body) {
        String title = body == null ? null : body.getTitle();
        return Result.success(service.create(user(id), title));
    }

    @GetMapping
    public Result<PageResult<ConversationView>> list(@RequestHeader(SecurityHeaders.USER_ID) String id,
                                                     @RequestParam(defaultValue = "1") int current,
                                                     @RequestParam(defaultValue = "20") int size) {
        return Result.success(service.list(user(id), current, size));
    }

    @GetMapping("/{conversationId}")
    public Result<ConversationView> detail(@RequestHeader(SecurityHeaders.USER_ID) String id, @PathVariable Long conversationId) {
        return Result.success(service.conversation(user(id), conversationId));
    }

    @GetMapping("/{conversationId}/messages")
    public Result<MessagePageView> messages(@RequestHeader(SecurityHeaders.USER_ID) String id,
                                            @PathVariable Long conversationId,
                                            @RequestParam(required = false) Long beforeId,
                                            @RequestParam(defaultValue = "20") int size) {
        return Result.success(service.messages(user(id), conversationId, beforeId, size));
    }

    @PostMapping("/{conversationId}/messages")
    public Result<SendMessageView> send(@RequestHeader(SecurityHeaders.USER_ID) String id,
                                        @PathVariable Long conversationId, @RequestBody SendCommand command) {
        return Result.success(service.send(user(id), conversationId, command.getRequestId(), command.getMessage(), command.getTaskId()));
    }

    @PostMapping(value = "/{conversationId}/messages/stream",
            produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@RequestHeader(SecurityHeaders.USER_ID) String id,
                             @PathVariable Long conversationId,
                             @RequestBody SendCommand command) {
        Long userId = user(id);
        SseEmitter emitter = new SseEmitter(300_000L);
        emitter.onTimeout(emitter::complete);
        streamExecutor.execute(() -> {
            try {
                service.stream(userId, conversationId, command.getRequestId(), command.getMessage(), command.getTaskId(),
                        (event, data) -> send(emitter, event, data));
                emitter.complete();
            } catch (ClientDisconnectedException exception) {
                emitter.complete();
            } catch (BusinessException exception) {
                sendError(emitter, exception.getErrorCode(), exception.getMessage());
            } catch (Exception exception) {
                LOGGER.error("AI SSE stream failed");
                sendError(emitter, "AI_STREAM_FAILED", "AI 服务暂不可用，请稍后重试。");
            }
        });
        return emitter;
    }

    @PostMapping("/{conversationId}/messages/cancel")
    public Result<Map<String, String>> cancel(@RequestHeader(SecurityHeaders.USER_ID) String id,
            @PathVariable Long conversationId, @RequestBody CancelCommand command) {
        return Result.success(service.cancel(user(id), conversationId, command.requestId, command.executionVersion));
    }

    @DeleteMapping("/{conversationId}/tasks/{taskId}")
    public Result<List<PendingTaskView>> dismiss(
            @RequestHeader(SecurityHeaders.USER_ID) String id, @PathVariable Long conversationId, @PathVariable String taskId) {
        return Result.success(service.dismiss(user(id), conversationId, taskId));
    }

    @PutMapping("/{conversationId}/close")
    public Result<Void> close(@RequestHeader(SecurityHeaders.USER_ID) String id, @PathVariable Long conversationId) {
        service.close(user(id), conversationId); return Result.success();
    }

    @DeleteMapping("/{conversationId}")
    public Result<Void> delete(@RequestHeader(SecurityHeaders.USER_ID) String id, @PathVariable Long conversationId) {
        service.delete(user(id), conversationId); return Result.success();
    }

    private Long user(String id) { return TrustedRequest.requiredId(id, "用户"); }

    private void send(SseEmitter emitter, String event, Object data) {
        try {
            emitter.send(SseEmitter.event().name(event).data(data, MediaType.APPLICATION_JSON));
        } catch (IOException | IllegalStateException exception) {
            throw new ClientDisconnectedException(exception);
        }
    }

    private void sendError(SseEmitter emitter, String code, String message) {
        Map<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("code", code);
        data.put("message", message);
        data.put("retryable", "CONVERSATION_BUSY".equals(code) || "AGENT_UNAVAILABLE".equals(code)
                || "AI_STREAM_FAILED".equals(code) || "AGENT_RESPONSE_INVALID".equals(code));
        try {
            send(emitter, "error", data);
        } catch (ClientDisconnectedException ignored) {
            // 浏览器已关闭连接，无需再次写入。
        } finally {
            emitter.complete();
        }
    }

    private static class ClientDisconnectedException extends RuntimeException {
        ClientDisconnectedException(Throwable cause) { super(cause); }
    }

    public static class CancelCommand {
        public String requestId;
        public Integer executionVersion;
    }

    public static class SendCommand {
        private String taskId;
        public String getTaskId() { return taskId; }
        public void setTaskId(String taskId) { this.taskId = taskId; }
        private String requestId; private String message;
        public String getRequestId() { return requestId; } public void setRequestId(String requestId) { this.requestId = requestId; }
        public String getMessage() { return message; } public void setMessage(String message) { this.message = message; }
    }
}
