package com.medicine.controller.user;

import com.medicine.common.result.Result;
import com.medicine.interceptor.UserAuthInterceptor;
import com.medicine.pojo.dto.CartAddDTO;
import com.medicine.pojo.dto.CartQuantityDTO;
import com.medicine.pojo.dto.CartSelectedDTO;
import com.medicine.pojo.vo.CartVO;
import com.medicine.service.ShoppingCartService;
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

@RestController
@RequestMapping("/api/user/cart")
public class UserCartController {

    private final ShoppingCartService cartService;

    public UserCartController(ShoppingCartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public Result<CartVO> getCart(
            @RequestAttribute(UserAuthInterceptor.USER_ID_ATTRIBUTE) Long userId) {
        return Result.success(cartService.getCart(userId));
    }

    @PostMapping("/items")
    public Result<CartVO> add(
            @RequestAttribute(UserAuthInterceptor.USER_ID_ATTRIBUTE) Long userId,
            @Valid @RequestBody CartAddDTO dto) {
        return Result.success(cartService.add(userId, dto.getSkuId(), dto.getQuantity()));
    }

    @PutMapping("/items/{cartId}/quantity")
    public Result<CartVO> updateQuantity(
            @RequestAttribute(UserAuthInterceptor.USER_ID_ATTRIBUTE) Long userId,
            @PathVariable Long cartId,
            @Valid @RequestBody CartQuantityDTO dto) {
        return Result.success(cartService.updateQuantity(userId, cartId, dto.getQuantity()));
    }

    @PutMapping("/items/{cartId}/selected")
    public Result<CartVO> updateSelected(
            @RequestAttribute(UserAuthInterceptor.USER_ID_ATTRIBUTE) Long userId,
            @PathVariable Long cartId,
            @Valid @RequestBody CartSelectedDTO dto) {
        return Result.success(cartService.updateSelected(userId, cartId, dto.getSelected()));
    }

    @DeleteMapping("/items/{cartId}")
    public Result<CartVO> delete(
            @RequestAttribute(UserAuthInterceptor.USER_ID_ATTRIBUTE) Long userId,
            @PathVariable Long cartId) {
        return Result.success(cartService.delete(userId, cartId));
    }

    @DeleteMapping("/invalid-items")
    public Result<CartVO> clearInvalid(
            @RequestAttribute(UserAuthInterceptor.USER_ID_ATTRIBUTE) Long userId) {
        return Result.success(cartService.clearInvalid(userId));
    }
}
