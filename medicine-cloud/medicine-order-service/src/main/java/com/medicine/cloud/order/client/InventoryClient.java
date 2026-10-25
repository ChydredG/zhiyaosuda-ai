package com.medicine.cloud.order.client;

import com.medicine.cloud.contract.inventory.InventoryAvailability;
import com.medicine.cloud.contract.inventory.InventoryReservationRequest;
import com.medicine.cloud.contract.inventory.InventoryReservationResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "medicine-inventory-service")
public interface InventoryClient {
    @GetMapping("/internal/inventory/{skuId}")
    InventoryAvailability availability(@PathVariable("skuId") Long skuId);

    @PostMapping("/internal/inventory/reservations")
    InventoryReservationResponse reserve(@RequestBody InventoryReservationRequest request);

    @GetMapping("/internal/inventory/reservations/{reservationNo}")
    InventoryReservationResponse reservation(@PathVariable("reservationNo") String reservationNo);

    @PostMapping("/internal/inventory/reservations/{reservationNo}/confirm")
    InventoryReservationResponse confirm(@PathVariable("reservationNo") String reservationNo);

    @PostMapping("/internal/inventory/reservations/{reservationNo}/release")
    InventoryReservationResponse release(@PathVariable("reservationNo") String reservationNo,
                                         @RequestParam("reason") String reason);

    @PostMapping("/internal/inventory/restore")
    void restore(@RequestBody InventoryReservationRequest request,
                 @RequestParam("changeType") String changeType,
                 @RequestParam("reason") String reason);
}
