package com.medicine.cloud.catalog.client;

import com.medicine.cloud.contract.inventory.InventoryAvailability;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "medicine-inventory-service")
public interface InventoryClient {
    @GetMapping("/internal/inventory/{skuId}")
    InventoryAvailability availability(@PathVariable("skuId") Long skuId);

    @PostMapping("/internal/inventory/{skuId}/initialize")
    void initialize(@PathVariable("skuId") Long skuId,
                    @RequestParam("stock") int stock,
                    @RequestParam("warningThreshold") int warningThreshold);
}
