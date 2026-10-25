package com.medicine.cloud.order.controller;

import com.medicine.cloud.common.api.Result;
import com.medicine.cloud.common.api.PageResult;
import com.medicine.cloud.common.security.SecurityHeaders;
import com.medicine.cloud.common.security.TrustedRequest;
import com.medicine.cloud.order.service.OrderApplicationService;
import com.medicine.cloud.order.vo.CheckoutPreviewView;
import com.medicine.cloud.order.vo.OrderView;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/user/orders")
public class OrderController {
    private final OrderApplicationService orderService;

    public OrderController(OrderApplicationService orderService) { this.orderService = orderService; }

    @GetMapping("/preview")
    public Result<CheckoutPreviewView> preview(@RequestHeader(SecurityHeaders.USER_ID) String id) {
        return Result.success(orderService.preview(TrustedRequest.requiredId(id, "用户")));
    }

    @PostMapping
    public Result<OrderView> submit(@RequestHeader(SecurityHeaders.USER_ID) String id,
                                    @RequestBody SubmitCommand command) {
        return Result.success(orderService.submit(TrustedRequest.requiredId(id, "用户"), command.getAddressId(), command.getIdempotencyKey()));
    }

    @GetMapping
    public Result<List<OrderView>> list(@RequestHeader(SecurityHeaders.USER_ID) String id,
                                        @RequestParam(required = false) String status) {
        return Result.success(orderService.list(TrustedRequest.requiredId(id, "用户"), status));
    }

    @GetMapping("/page")
    public Result<PageResult<OrderView>> page(@RequestHeader(SecurityHeaders.USER_ID) String id,
                                              @RequestParam(required = false) String status,
                                              @RequestParam(defaultValue = "1") int current,
                                              @RequestParam(defaultValue = "20") int size) {
        return Result.success(orderService.userPage(TrustedRequest.requiredId(id, "用户"), status, current, size));
    }

    @GetMapping("/{orderId}")
    public Result<OrderView> detail(@RequestHeader(SecurityHeaders.USER_ID) String id, @PathVariable Long orderId) {
        return Result.success(orderService.detail(TrustedRequest.requiredId(id, "用户"), orderId));
    }

    @PostMapping("/{orderId}/cancel")
    public Result<OrderView> cancel(@RequestHeader(SecurityHeaders.USER_ID) String id,
                                    @PathVariable Long orderId, @RequestBody(required = false) ReasonCommand command) {
        return Result.success(orderService.cancel(TrustedRequest.requiredId(id, "用户"), orderId,
                command == null ? "用户取消订单" : command.getReason()));
    }

    public static class SubmitCommand {
        private Long addressId; private String idempotencyKey;
        public Long getAddressId() { return addressId; } public void setAddressId(Long addressId) { this.addressId = addressId; }
        public String getIdempotencyKey() { return idempotencyKey; } public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }
    }
    public static class ReasonCommand {
        private String reason;
        public String getReason() { return reason; } public void setReason(String reason) { this.reason = reason; }
    }
}
