package com.medicine.cloud.aichat.controller;

import com.medicine.cloud.aichat.dto.CreateConversationCommand;
import com.medicine.cloud.aichat.service.AiConversationService;
import com.medicine.cloud.aichat.vo.ConversationView;
import com.medicine.cloud.aichat.vo.MessagePageView;
import com.medicine.cloud.aichat.vo.SendMessageView;
import com.medicine.cloud.common.api.Result;
import com.medicine.cloud.common.api.PageResult;
import com.medicine.cloud.common.security.SecurityHeaders;
import com.medicine.cloud.common.security.TrustedRequest;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/user/agent/conversations")
public class AiConversationController {
    private final AiConversationService service;

    public AiConversationController(AiConversationService service) {
        this.service = service;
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
        return Result.success(service.send(user(id), conversationId, command.getRequestId(), command.getMessage()));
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

    public static class SendCommand {
        private String requestId; private String message;
        public String getRequestId() { return requestId; } public void setRequestId(String requestId) { this.requestId = requestId; }
        public String getMessage() { return message; } public void setMessage(String message) { this.message = message; }
    }
}
