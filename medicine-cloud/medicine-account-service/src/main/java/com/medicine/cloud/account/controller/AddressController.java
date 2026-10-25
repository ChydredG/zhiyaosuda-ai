package com.medicine.cloud.account.controller;

import com.medicine.cloud.account.service.AddressService;
import com.medicine.cloud.account.vo.AddressView;
import com.medicine.cloud.common.api.Result;
import com.medicine.cloud.common.security.SecurityHeaders;
import com.medicine.cloud.common.security.TrustedRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/user/addresses")
public class AddressController {
    private final AddressService addressService;

    public AddressController(AddressService addressService) {
        this.addressService = addressService;
    }

    @GetMapping
    public Result<List<AddressView>> list(@RequestHeader(SecurityHeaders.USER_ID) String id) {
        return Result.success(addressService.list(TrustedRequest.requiredId(id, "用户")));
    }

    @PostMapping
    public Result<AddressView> create(@RequestHeader(SecurityHeaders.USER_ID) String id,
                                      @RequestBody AddressService.AddressCommand command) {
        return Result.success(addressService.create(TrustedRequest.requiredId(id, "用户"), command));
    }

    @PutMapping("/{addressId}")
    public Result<AddressView> update(@RequestHeader(SecurityHeaders.USER_ID) String id,
                                      @PathVariable Long addressId,
                                      @RequestBody AddressService.AddressCommand command) {
        return Result.success(addressService.update(TrustedRequest.requiredId(id, "用户"), addressId, command));
    }

    @DeleteMapping("/{addressId}")
    public Result<Void> delete(@RequestHeader(SecurityHeaders.USER_ID) String id, @PathVariable Long addressId) {
        addressService.delete(TrustedRequest.requiredId(id, "用户"), addressId);
        return Result.success();
    }

    @PutMapping("/{addressId}/default")
    public Result<AddressView> setDefault(@RequestHeader(SecurityHeaders.USER_ID) String id,
                                          @PathVariable Long addressId) {
        return Result.success(addressService.setDefault(TrustedRequest.requiredId(id, "用户"), addressId));
    }
}
