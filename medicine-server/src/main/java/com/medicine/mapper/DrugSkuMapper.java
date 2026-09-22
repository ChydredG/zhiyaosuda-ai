package com.medicine.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.pojo.entity.DrugSku;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface DrugSkuMapper extends BaseMapper<DrugSku> {
    /** 原子增加锁定库存；可售库存不足时返回 0。 */
    @Update("UPDATE drug_sku SET locked_quantity = locked_quantity + #{quantity}, version = version + 1 " +
            "WHERE id = #{skuId} AND status = 1 AND deleted = 0 " +
            "AND stock_quantity - locked_quantity >= #{quantity}")
    int lockStock(@Param("skuId") Long skuId, @Param("quantity") Integer quantity);

    /** 退款时释放锁定库存；锁定量不足时返回 0，防止重复释放。 */
    @Update("UPDATE drug_sku SET locked_quantity = locked_quantity - #{quantity}, version = version + 1 " +
            "WHERE id = #{skuId} AND locked_quantity >= #{quantity}")
    int releaseLockedStock(@Param("skuId") Long skuId, @Param("quantity") Integer quantity);

    /** 配送完成后同时扣减总库存和锁定库存，并累计销量。 */
    @Update("UPDATE drug_sku SET stock_quantity = stock_quantity - #{quantity}, " +
            "locked_quantity = locked_quantity - #{quantity}, sales_count = COALESCE(sales_count, 0) + #{quantity}, version = version + 1 " +
            "WHERE id = #{skuId} AND stock_quantity >= #{quantity} AND locked_quantity >= #{quantity}")
    int completeSale(@Param("skuId") Long skuId, @Param("quantity") Integer quantity);
}
