package com.medicine.cloud.delivery.controller;

import com.medicine.cloud.common.api.Result;
import com.medicine.cloud.common.api.PageResult;
import com.medicine.cloud.delivery.service.DeliveryService;
import com.medicine.cloud.delivery.vo.DeliveryTaskView;
import com.medicine.cloud.delivery.vo.RiderStateView;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class AdminDeliveryController {
    private final DeliveryService deliveryService;

    public AdminDeliveryController(DeliveryService deliveryService) { this.deliveryService = deliveryService; }

    @GetMapping("/api/admin/riders/page")
    public Result<PageResult<RiderStateView>> riders(@RequestParam(defaultValue="1") int current,
                                                     @RequestParam(defaultValue="20") int size) {
        return Result.success(deliveryService.ridersPage(current, size));
    }

    @PostMapping("/api/admin/riders")
    public Result<RiderStateView> create(@RequestBody Map<String, Object> command) {
        return Result.success(deliveryService.createRider(command));
    }

    @PutMapping("/api/admin/riders/{riderId}")
    public Result<RiderStateView> update(@PathVariable Long riderId, @RequestBody Map<String, Object> command) {
        return Result.success(deliveryService.updateRider(riderId, command));
    }

    @DeleteMapping("/api/admin/riders/{riderId}")
    public Result<Void> delete(@PathVariable Long riderId) {
        deliveryService.deleteRider(riderId);
        return Result.success();
    }

    @PostMapping("/api/admin/orders/{orderId}/assign-rider")
    public Result<DeliveryTaskView> assign(@PathVariable Long orderId, @RequestBody AssignCommand command) {
        return Result.success(deliveryService.assign(orderId, command.getRiderId()));
    }

    public static class AssignCommand {
        private Long riderId;
        public Long getRiderId() { return riderId; }
        public void setRiderId(Long riderId) { this.riderId = riderId; }
    }
}
