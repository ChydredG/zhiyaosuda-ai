package com.medicine.cloud.inventory.controller;

import com.medicine.cloud.common.api.Result;
import com.medicine.cloud.common.api.PageResult;
import com.medicine.cloud.common.security.SecurityHeaders;
import com.medicine.cloud.common.security.TrustedRequest;
import com.medicine.cloud.contract.inventory.InventoryAvailability;
import com.medicine.cloud.contract.inventory.InventoryReservationRequest;
import com.medicine.cloud.contract.inventory.InventoryReservationResponse;
import com.medicine.cloud.inventory.service.InventoryService;
import com.medicine.cloud.inventory.vo.InventoryChangeView;
import com.medicine.cloud.inventory.vo.InventorySkuView;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.Map;

@RestController
public class InventoryController {
    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping("/internal/inventory/{skuId}")
    public InventoryAvailability availability(@PathVariable Long skuId) {
        return inventoryService.availability(skuId);
    }

    @PostMapping("/internal/inventory/reservations")
    public InventoryReservationResponse reserve(@Valid @RequestBody InventoryReservationRequest request) {
        return inventoryService.reserve(request);
    }

    @GetMapping("/internal/inventory/reservations/{reservationNo}")
    public InventoryReservationResponse reservation(@PathVariable String reservationNo) {
        return inventoryService.reservation(reservationNo);
    }

    @PostMapping("/internal/inventory/reservations/{reservationNo}/confirm")
    public InventoryReservationResponse confirm(@PathVariable String reservationNo) {
        return inventoryService.confirm(reservationNo);
    }

    @PostMapping("/internal/inventory/reservations/{reservationNo}/release")
    public InventoryReservationResponse release(@PathVariable String reservationNo,
                                                @RequestParam(defaultValue = "订单未创建") String reason) {
        return inventoryService.release(reservationNo, reason);
    }

    @PostMapping("/internal/inventory/restore")
    public void restore(@Valid @RequestBody InventoryReservationRequest request,
                        @RequestParam(defaultValue = "CANCEL_IN") String changeType,
                        @RequestParam(defaultValue = "订单取消恢复") String reason) {
        inventoryService.restore(request, changeType, reason);
    }

    @GetMapping("/api/admin/inventory/low-stock")
    public Result<PageResult<InventorySkuView>> lowStock(@RequestParam(defaultValue = "1") int current,
                                                         @RequestParam(defaultValue = "20") int size) {
        return Result.success(inventoryService.lowStockPage(current, size));
    }

    @PostMapping("/api/admin/inventory/adjust")
    public Result<InventoryAvailability> adjust(@RequestHeader(SecurityHeaders.ADMIN_ID) String adminHeader,
                                                @RequestBody AdjustCommand command) {
        Long adminId = TrustedRequest.requiredId(adminHeader, "管理员");
        return Result.success(inventoryService.adjust(adminId, command.getSkuId(), command.getOperation(), command.getQuantity(), command.getReason()));
    }

    @GetMapping("/api/admin/inventory/changes/page")
    public Result<PageResult<InventoryChangeView>> changes(@RequestParam(required = false) Long skuId,
                                                           @RequestParam(required = false) String changeType,
                                                           @RequestParam(defaultValue = "1") int current,
                                                           @RequestParam(defaultValue = "20") int size) {
        return Result.success(inventoryService.changes(skuId, changeType, current, size));
    }

    @PostMapping("/internal/inventory/{skuId}/initialize")
    public void initialize(@PathVariable Long skuId,
                           @RequestParam(defaultValue = "0") int stock,
                           @RequestParam(defaultValue = "10") int warningThreshold) {
        inventoryService.initialize(skuId, stock, warningThreshold);
    }

    @GetMapping("/internal/inventory/stats")
    public Map<String, Object> stats() {
        Map<String, Object> result = new java.util.LinkedHashMap<String, Object>();
        result.put("lowStockSkuCount", inventoryService.lowStockCount());
        return result;
    }

    public static class AdjustCommand {
        private Long skuId;
        private String operation;
        private int quantity;
        private String reason;
        public Long getSkuId() { return skuId; }
        public void setSkuId(Long skuId) { this.skuId = skuId; }
        public String getOperation() { return operation; }
        public void setOperation(String operation) { this.operation = operation; }
        public int getQuantity() { return quantity; }
        public void setQuantity(int quantity) { this.quantity = quantity; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }
}
