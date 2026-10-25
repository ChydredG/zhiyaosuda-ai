package com.medicine.cloud.delivery.client;

import com.medicine.cloud.contract.order.OrderStatusCommand;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@FeignClient(name = "medicine-order-service")
public interface OrderClient {
    @GetMapping("/internal/orders/{orderId}")
    Map<String, Object> order(@PathVariable("orderId") Long orderId);

    @PutMapping("/internal/orders/{orderId}/status")
    void status(@PathVariable("orderId") Long orderId, @RequestBody OrderStatusCommand command);
}
