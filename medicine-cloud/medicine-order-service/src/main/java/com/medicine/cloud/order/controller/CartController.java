package com.medicine.cloud.order.controller;

import com.medicine.cloud.common.api.Result;
import com.medicine.cloud.common.security.SecurityHeaders;
import com.medicine.cloud.common.security.TrustedRequest;
import com.medicine.cloud.order.service.CartService;
import com.medicine.cloud.order.vo.CartView;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/user/cart")
public class CartController {
    private final CartService cartService;

    public CartController(CartService cartService) { this.cartService = cartService; }

    @GetMapping
    public Result<CartView> get(@RequestHeader(SecurityHeaders.USER_ID) String id) {
        return Result.success(cartService.cart(TrustedRequest.requiredId(id, "用户")));
    }

    @PostMapping("/items")
    public Result<CartView> add(@RequestHeader(SecurityHeaders.USER_ID) String id, @RequestBody AddCommand command) {
        return Result.success(cartService.add(TrustedRequest.requiredId(id, "用户"), command.getSkuId(), command.getQuantity()));
    }

    @PutMapping("/items/{cartId}/quantity")
    public Result<CartView> quantity(@RequestHeader(SecurityHeaders.USER_ID) String id,
                                     @PathVariable Long cartId, @RequestBody QuantityCommand command) {
        return Result.success(cartService.quantity(TrustedRequest.requiredId(id, "用户"), cartId, command.getQuantity()));
    }

    @PutMapping("/items/{cartId}/selected")
    public Result<CartView> selected(@RequestHeader(SecurityHeaders.USER_ID) String id,
                                     @PathVariable Long cartId, @RequestBody SelectedCommand command) {
        return Result.success(cartService.selected(TrustedRequest.requiredId(id, "用户"), cartId, command.isSelected()));
    }

    @DeleteMapping("/items/{cartId}")
    public Result<CartView> delete(@RequestHeader(SecurityHeaders.USER_ID) String id, @PathVariable Long cartId) {
        return Result.success(cartService.delete(TrustedRequest.requiredId(id, "用户"), cartId));
    }

    @DeleteMapping("/invalid-items")
    public Result<CartView> clearInvalid(@RequestHeader(SecurityHeaders.USER_ID) String id) {
        return Result.success(cartService.clearInvalid(TrustedRequest.requiredId(id, "用户")));
    }

    public static class AddCommand {
        private Long skuId; private int quantity;
        public Long getSkuId() { return skuId; } public void setSkuId(Long skuId) { this.skuId = skuId; }
        public int getQuantity() { return quantity; } public void setQuantity(int quantity) { this.quantity = quantity; }
    }
    public static class QuantityCommand {
        private int quantity;
        public int getQuantity() { return quantity; } public void setQuantity(int quantity) { this.quantity = quantity; }
    }
    public static class SelectedCommand {
        private boolean selected;
        public boolean isSelected() { return selected; } public void setSelected(boolean selected) { this.selected = selected; }
    }
}
