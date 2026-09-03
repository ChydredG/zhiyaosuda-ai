package com.medicine.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.pojo.entity.ShoppingCart;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ShoppingCartMapper extends BaseMapper<ShoppingCart> {
    @Select("SELECT * FROM shopping_cart WHERE user_id = #{userId} AND sku_id = #{skuId} FOR UPDATE")
    ShoppingCart selectByUserAndSkuForUpdate(@Param("userId") Long userId, @Param("skuId") Long skuId);

    @Select("SELECT * FROM shopping_cart WHERE id = #{cartId} AND user_id = #{userId} FOR UPDATE")
    ShoppingCart selectOwnedByIdForUpdate(@Param("userId") Long userId, @Param("cartId") Long cartId);
}
