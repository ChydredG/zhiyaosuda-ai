package com.medicine.cloud.order.controller;

import com.medicine.cloud.common.api.Result;
import com.medicine.cloud.common.api.PageResult;
import com.medicine.cloud.order.service.OrderApplicationService;
import com.medicine.cloud.order.vo.OrderView;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/orders")
public class AdminOrderController {
    private final OrderApplicationService orderService;

    public AdminOrderController(OrderApplicationService orderService) { this.orderService = orderService; }

    @GetMapping("/page")
    public Result<PageResult<OrderView>> page(@RequestParam(required = false) String status,
                                              @RequestParam(defaultValue = "1") int current,
                                              @RequestParam(defaultValue = "20") int size) {
        return Result.success(orderService.adminPage(status, current, size));
    }

    @GetMapping("/{orderId}")
    public Result<OrderView> detail(@PathVariable Long orderId) {
        return Result.success(orderService.adminDetail(orderId));
    }

    @PostMapping("/{orderId}/prepare")
    public Result<OrderView> prepare(@PathVariable Long orderId) {
        return Result.success(orderService.prepare(orderId));
    }

    @PostMapping("/{orderId}/refund")
    public Result<OrderView> refund(@PathVariable Long orderId,
                                    @RequestBody(required = false) OrderController.ReasonCommand command) {
        return Result.success(orderService.refund(orderId, command == null ? "管理员退款" : command.getReason()));
    }
}
