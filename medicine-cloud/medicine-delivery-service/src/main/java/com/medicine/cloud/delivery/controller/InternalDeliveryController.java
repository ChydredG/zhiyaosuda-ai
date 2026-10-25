package com.medicine.cloud.delivery.controller;

import com.medicine.cloud.delivery.service.DeliveryService;
import com.medicine.cloud.delivery.vo.DeliveryStatsView;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class InternalDeliveryController {
    private final DeliveryService deliveryService;

    public InternalDeliveryController(DeliveryService deliveryService) {
        this.deliveryService = deliveryService;
    }

    @GetMapping("/internal/delivery/stats")
    public DeliveryStatsView stats() {
        return deliveryService.platformStats();
    }
}
