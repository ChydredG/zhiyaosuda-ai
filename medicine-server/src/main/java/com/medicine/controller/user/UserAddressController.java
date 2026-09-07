package com.medicine.controller.user;

import com.medicine.common.result.Result;
import com.medicine.interceptor.UserAuthInterceptor;
import com.medicine.pojo.dto.UserAddressDTO;
import com.medicine.pojo.vo.UserAddressItemVO;
import com.medicine.service.UserAddressService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

@Validated
@RestController("userAddressBusinessController")
@RequestMapping("/api/user/addresses")
public class UserAddressController {

    private final UserAddressService addressService;

    public UserAddressController(UserAddressService addressService) {
        this.addressService = addressService;
    }

    @GetMapping
    public Result<List<UserAddressItemVO>> list(
            @RequestAttribute(UserAuthInterceptor.USER_ID_ATTRIBUTE) Long userId) {
        return Result.success(addressService.listByUserId(userId));
    }

    @PostMapping
    public Result<UserAddressItemVO> create(
            @RequestAttribute(UserAuthInterceptor.USER_ID_ATTRIBUTE) Long userId,
            @Valid @RequestBody UserAddressDTO dto) {
        return Result.success(addressService.create(userId, dto));
    }

    @PutMapping("/{addressId}")
    public Result<UserAddressItemVO> update(
            @RequestAttribute(UserAuthInterceptor.USER_ID_ATTRIBUTE) Long userId,
            @PathVariable Long addressId,
            @Valid @RequestBody UserAddressDTO dto) {
        return Result.success(addressService.update(userId, addressId, dto));
    }

    @DeleteMapping("/{addressId}")
    public Result<Void> delete(
            @RequestAttribute(UserAuthInterceptor.USER_ID_ATTRIBUTE) Long userId,
            @PathVariable Long addressId) {
        addressService.delete(userId, addressId);
        return Result.success();
    }

    @PutMapping("/{addressId}/default")
    public Result<UserAddressItemVO> setDefault(
            @RequestAttribute(UserAuthInterceptor.USER_ID_ATTRIBUTE) Long userId,
            @PathVariable Long addressId) {
        return Result.success(addressService.setDefault(userId, addressId));
    }
}
