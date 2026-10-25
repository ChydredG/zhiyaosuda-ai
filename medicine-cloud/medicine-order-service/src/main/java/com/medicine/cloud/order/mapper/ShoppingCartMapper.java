package com.medicine.cloud.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.cloud.order.entity.ShoppingCartEntity;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface ShoppingCartMapper extends BaseMapper<ShoppingCartEntity> {
    @Select("SELECT * FROM shopping_cart WHERE user_id=#{userId} ORDER BY id DESC")
    List<ShoppingCartEntity> selectByUserId(@Param("userId") Long userId);

    @Select("SELECT * FROM shopping_cart WHERE user_id=#{userId} AND sku_id=#{skuId} FOR UPDATE")
    ShoppingCartEntity selectForUpdate(@Param("userId") Long userId, @Param("skuId") Long skuId);

    @Select("SELECT * FROM shopping_cart WHERE id=#{cartId} AND user_id=#{userId}")
    ShoppingCartEntity selectOwned(@Param("userId") Long userId, @Param("cartId") Long cartId);

    @Select("SELECT * FROM shopping_cart WHERE user_id=#{userId} AND selected=1 ORDER BY id")
    List<ShoppingCartEntity> selectCheckout(@Param("userId") Long userId);

    @Update("UPDATE shopping_cart SET quantity=#{quantity},selected=1 WHERE id=#{cartId}")
    int mergeQuantity(@Param("cartId") Long cartId, @Param("quantity") int quantity);

    @Update("UPDATE shopping_cart SET quantity=#{quantity} WHERE id=#{cartId} AND user_id=#{userId}")
    int updateQuantity(@Param("userId") Long userId, @Param("cartId") Long cartId,
                       @Param("quantity") int quantity);

    @Update("UPDATE shopping_cart SET selected=#{selected} WHERE id=#{cartId} AND user_id=#{userId}")
    int updateSelected(@Param("userId") Long userId, @Param("cartId") Long cartId,
                       @Param("selected") int selected);

    @Delete("DELETE FROM shopping_cart WHERE id=#{cartId} AND user_id=#{userId}")
    int deleteOwned(@Param("userId") Long userId, @Param("cartId") Long cartId);

    @Delete("DELETE FROM shopping_cart WHERE user_id=#{userId} AND selected=1")
    int deleteSelected(@Param("userId") Long userId);
}
