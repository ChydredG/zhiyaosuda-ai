package com.medicine.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.medicine.pojo.entity.ShoppingCart;
import com.medicine.pojo.vo.CartVO;

public interface ShoppingCartService extends IService<ShoppingCart> {
    CartVO getCart(Long userId);

    CartVO add(Long userId, Long skuId, Integer quantity);

    CartVO updateQuantity(Long userId, Long cartId, Integer quantity);

    CartVO updateSelected(Long userId, Long cartId, boolean selected);

    CartVO delete(Long userId, Long cartId);

    CartVO clearInvalid(Long userId);
}
