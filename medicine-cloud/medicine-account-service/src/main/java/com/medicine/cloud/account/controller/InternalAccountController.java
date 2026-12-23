package com.medicine.cloud.account.controller;

import com.medicine.cloud.account.service.AccountService;
import com.medicine.cloud.account.dto.RiderCommand;
import com.medicine.cloud.account.vo.RiderAccountView;
import com.medicine.cloud.contract.account.AddressSnapshot;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import java.util.Map;

@RestController
@RequestMapping("/internal/accounts")
public class InternalAccountController {
    private final AccountService accountService;

    @PostMapping("/ai/active-admin")
    public boolean activeAdmin(@RequestBody Long adminId) {
        accountService.currentAdmin(adminId);
        return true;
    }

    public InternalAccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping("/users/{userId}/addresses/{addressId}")
    public AddressSnapshot address(@PathVariable Long userId, @PathVariable Long addressId) {
        return accountService.addressSnapshot(userId, addressId);
    }

    @PostMapping("/riders")
    public RiderAccountView createRider(@RequestBody RiderCommand command) {
        return accountService.saveRider(null, command);
    }

    @PutMapping("/riders/{riderId}")
    public RiderAccountView updateRider(@PathVariable Long riderId, @RequestBody RiderCommand command) {
        return accountService.saveRider(riderId, command);
    }

    @DeleteMapping("/riders/{riderId}")
    public void deleteRider(@PathVariable Long riderId) {
        accountService.deleteRider(riderId);
    }

    @GetMapping("/stats")
    public Map<String, Object> stats() {
        return accountService.stats();
    }
}
