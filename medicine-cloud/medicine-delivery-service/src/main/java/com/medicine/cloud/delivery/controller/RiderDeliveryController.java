package com.medicine.cloud.delivery.controller;

import com.medicine.cloud.common.api.Result;
import com.medicine.cloud.common.security.SecurityHeaders;
import com.medicine.cloud.common.security.TrustedRequest;
import com.medicine.cloud.delivery.service.DeliveryService;
import com.medicine.cloud.delivery.vo.DeliveryTaskView;
import com.medicine.cloud.delivery.vo.RiderStateView;
import com.medicine.cloud.delivery.vo.RiderStatsView;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class RiderDeliveryController {
    private final DeliveryService deliveryService;

    public RiderDeliveryController(DeliveryService deliveryService) { this.deliveryService = deliveryService; }

    @GetMapping("/api/rider/orders")
    public Result<List<DeliveryTaskView>> tasks(@RequestHeader(SecurityHeaders.RIDER_ID) String id,
                                                @RequestParam(required = false) String status) {
        return Result.success(deliveryService.tasks(rider(id), status));
    }

    @GetMapping("/api/rider/orders/{orderId}")
    public Result<DeliveryTaskView> detail(@RequestHeader(SecurityHeaders.RIDER_ID) String id, @PathVariable Long orderId) {
        return Result.success(deliveryService.ownedTask(rider(id), orderId));
    }

    @PostMapping("/api/rider/orders/{orderId}/accept")
    public Result<DeliveryTaskView> accept(@RequestHeader(SecurityHeaders.RIDER_ID) String id, @PathVariable Long orderId) {
        return Result.success(deliveryService.accept(rider(id), orderId));
    }

    @PostMapping("/api/rider/orders/{orderId}/reject")
    public Result<Void> reject(@RequestHeader(SecurityHeaders.RIDER_ID) String id, @PathVariable Long orderId, @RequestBody ReasonCommand command) {
        deliveryService.reject(rider(id), orderId, command.getReason());
        return Result.success();
    }

    @PostMapping("/api/rider/orders/{orderId}/pickup")
    public Result<DeliveryTaskView> pickup(@RequestHeader(SecurityHeaders.RIDER_ID) String id, @PathVariable Long orderId) {
        return Result.success(deliveryService.pickup(rider(id), orderId));
    }

    @PostMapping("/api/rider/orders/{orderId}/complete")
    public Result<DeliveryTaskView> complete(@RequestHeader(SecurityHeaders.RIDER_ID) String id, @PathVariable Long orderId) {
        return Result.success(deliveryService.complete(rider(id), orderId));
    }

    @PostMapping("/api/rider/orders/{orderId}/exception")
    public Result<DeliveryTaskView> exception(@RequestHeader(SecurityHeaders.RIDER_ID) String id, @PathVariable Long orderId, @RequestBody ReasonCommand command) {
        return Result.success(deliveryService.exception(rider(id), orderId, command.getReason()));
    }

    @GetMapping("/api/rider/profile")
    public Result<RiderStateView> profile(@RequestHeader(SecurityHeaders.RIDER_ID) String id) {
        return Result.success(deliveryService.rider(rider(id)));
    }

    @GetMapping("/api/rider/profile/stats")
    public Result<RiderStatsView> stats(@RequestHeader(SecurityHeaders.RIDER_ID) String id) {
        return Result.success(deliveryService.stats(rider(id)));
    }

    @PutMapping("/api/rider/profile/work-status")
    public Result<RiderStateView> workStatus(@RequestHeader(SecurityHeaders.RIDER_ID) String id, @RequestBody WorkStatusCommand command) {
        return Result.success(deliveryService.updateWorkStatus(rider(id), command.getWorkStatus()));
    }

    private Long rider(String id) { return TrustedRequest.requiredId(id, "骑手"); }

    public static class ReasonCommand {
        private String reason;
        public String getReason() { return reason; } public void setReason(String reason) { this.reason = reason; }
    }
    public static class WorkStatusCommand {
        private String workStatus;
        public String getWorkStatus() { return workStatus; } public void setWorkStatus(String workStatus) { this.workStatus = workStatus; }
    }
}
