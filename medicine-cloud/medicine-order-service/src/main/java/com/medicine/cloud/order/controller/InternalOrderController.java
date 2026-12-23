package com.medicine.cloud.order.controller;

import com.medicine.cloud.contract.order.OrderStatusCommand;
import com.medicine.cloud.contract.order.OrderDigest;
import com.medicine.cloud.order.service.OrderApplicationService;
import com.medicine.cloud.order.vo.OrderStatsView;
import com.medicine.cloud.order.vo.OrderView;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@RestController
@RequestMapping("/internal/orders")
public class InternalOrderController {
    private final OrderApplicationService orderService;

    public InternalOrderController(OrderApplicationService orderService) {
        this.orderService = orderService;
    }

    @GetMapping("/{orderId}")
    public OrderView get(@PathVariable Long orderId) { return orderService.internalOrder(orderId); }

    @PutMapping("/{orderId}/status")
    public void status(@PathVariable Long orderId, @Valid @RequestBody OrderStatusCommand command) {
        orderService.internalStatus(orderId, command);
    }

    @GetMapping("/stats")
    public OrderStatsView stats() {
        return orderService.stats();
    }

    @PostMapping("/ai/digests")
    public java.util.List<OrderDigest> digests(@RequestBody OrderDigest.Query query) {
        return orderService.digests(query);
    }
}
