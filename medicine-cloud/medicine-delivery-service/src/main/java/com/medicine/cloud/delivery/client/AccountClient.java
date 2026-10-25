package com.medicine.cloud.delivery.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@FeignClient(name = "medicine-account-service")
public interface AccountClient {
    @PostMapping("/internal/accounts/riders")
    Map<String, Object> createRider(@RequestBody Map<String, Object> command);

    @PutMapping("/internal/accounts/riders/{riderId}")
    Map<String, Object> updateRider(@PathVariable("riderId") Long riderId, @RequestBody Map<String, Object> command);

    @DeleteMapping("/internal/accounts/riders/{riderId}")
    void deleteRider(@PathVariable("riderId") Long riderId);
}
