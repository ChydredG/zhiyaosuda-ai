package com.medicine.cloud.order.client;

import com.medicine.cloud.contract.account.AddressSnapshot;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "medicine-account-service")
public interface AccountClient {
    @GetMapping("/internal/accounts/users/{userId}/addresses/{addressId}")
    AddressSnapshot address(@PathVariable("userId") Long userId, @PathVariable("addressId") Long addressId);
}
