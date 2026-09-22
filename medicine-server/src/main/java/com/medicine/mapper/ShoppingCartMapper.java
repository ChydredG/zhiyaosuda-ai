package com.medicine.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.pojo.entity.ShoppingCart;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ShoppingCartMapper extends BaseMapper<ShoppingCart> {
    @Select("SELECT * FROM shopping_cart WHERE user_id = #{userId} AND sku_id = #{skuId} FOR UPDATE")
    ShoppingCart selectByUserAndSkuForUpdate(@Param("userId") Long userId, @Param("skuId") Long skuId);

    @Select("SELECT * FROM shopping_cart WHERE id = #{cartId} AND user_id = #{userId} FOR UPDATE")
    ShoppingCart selectOwnedByIdForUpdate(@Param("userId") Long userId, @Param("cartId") Long cartId);

    /** 锁定当前用户选中的购物车项，保证同一用户不能并发重复结算。 */
    @Select("SELECT * FROM shopping_cart WHERE user_id = #{userId} AND selected = 1 ORDER BY id FOR UPDATE")
    List<ShoppingCart> selectSelectedForUpdate(@Param("userId") Long userId);
}
