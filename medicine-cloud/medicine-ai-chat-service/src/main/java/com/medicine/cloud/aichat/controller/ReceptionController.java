package com.medicine.cloud.aichat.controller;

import com.medicine.cloud.aichat.client.PlatformReads;
import com.medicine.cloud.aichat.dto.ReceptionCommand;
import com.medicine.cloud.aichat.entity.AiConversationEntity;
import com.medicine.cloud.aichat.mapper.AiConversationMapper;
import com.medicine.cloud.aichat.service.ReceptionService;
import com.medicine.cloud.common.api.Result;
import com.medicine.cloud.common.exception.BusinessException;
import com.medicine.cloud.common.security.SecurityHeaders;
import com.medicine.cloud.common.security.TrustedRequest;
import com.medicine.cloud.contract.order.OrderDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class ReceptionController {
    private static final String USER = "/api/user/agent/conversations/{id}";
    private static final String ADMIN = "/api/admin/agent/reception";
    private final ReceptionService service;
    private final PlatformReads reads;
    private final AiConversationMapper sessions;
    private final boolean enabled;

    @ExceptionHandler({org.springframework.http.converter.HttpMessageNotReadableException.class,
            org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class})
    @ResponseStatus(org.springframework.http.HttpStatus.BAD_REQUEST)
    public Result<Void> invalid() {
        return Result.failure("接待或查询参数格式不正确");
    }

    public ReceptionController(ReceptionService service, PlatformReads reads, AiConversationMapper sessions,
                               @Value("${medicine.reception.order-read}") boolean enabled) {
        this.service = service;
        this.reads = reads;
        this.sessions = sessions;
        this.enabled = enabled;
    }

    @GetMapping("/api/user/agent/reception")
    public Result<Map<String,Object>> directory(@RequestHeader(SecurityHeaders.USER_ID) String identity) {
        TrustedRequest.requiredId(identity, "用户");
        return Result.success(service.directory());
    }

    @PostMapping("/api/user/agent/reception/display")
    public Result<Void> displayed(@RequestHeader(SecurityHeaders.USER_ID) String identity,
                                  @RequestBody Map<String,String> event) {
        TrustedRequest.requiredId(identity, "用户");
        service.displayed(event.get("target"));
        return Result.success();
    }

    @GetMapping(USER + "/orders")
    public Result<List<OrderDigest>> orders(@RequestHeader(SecurityHeaders.USER_ID) String identity,
                                           @PathVariable Long id, @RequestParam(required = false) Long orderId) {
        Long user = TrustedRequest.requiredId(identity, "用户");
        AiConversationEntity session = sessions.selectOwned(user, id);
        if (!enabled || session == null || !"ACTIVE".equals(session.getStatus()) || orderId != null && orderId <= 0)
            throw new BusinessException("ORDER_UNAVAILABLE", "请在我的订单中查看");
        return Result.success(reads.orders(user, orderId));
    }

    @GetMapping(USER + "/reception")
    public Result<Map<String,Object>> current(@RequestHeader(SecurityHeaders.USER_ID) String identity, @PathVariable Long id) {
        return Result.success(service.user(TrustedRequest.requiredId(identity, "用户"), id, null));
    }

    @PostMapping(USER + "/reception")
    public Result<Map<String,Object>> submit(@RequestHeader(SecurityHeaders.USER_ID) String identity,
                                              @PathVariable Long id, @RequestBody ReceptionCommand command) {
        return Result.success(service.user(TrustedRequest.requiredId(identity, "用户"), id, command));
    }

    @GetMapping(ADMIN)
    public Result<Map<String,Object>> desk(@RequestHeader(SecurityHeaders.ADMIN_ID) String identity) {
        return Result.success(service.desk(TrustedRequest.requiredId(identity, "管理员")));
    }

    @GetMapping(ADMIN + "/{id}")
    public Result<Map<String,Object>> ticket(@RequestHeader(SecurityHeaders.ADMIN_ID) String identity, @PathVariable Long id) {
        return Result.success(service.operate(TrustedRequest.requiredId(identity, "管理员"), id, null));
    }

    @PostMapping(ADMIN + "/{id}")
    public Result<Map<String,Object>> operate(@RequestHeader(SecurityHeaders.ADMIN_ID) String identity,
                                               @PathVariable Long id, @RequestBody ReceptionCommand command) {
        return Result.success(service.operate(TrustedRequest.requiredId(identity, "管理员"), id, command));
    }
}
