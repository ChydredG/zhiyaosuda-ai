package com.medicine.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.pojo.entity.DrugSku;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface DrugSkuMapper extends BaseMapper<DrugSku> {
    @Select("SELECT * FROM drug_sku WHERE id = #{skuId} AND deleted = 0 FOR UPDATE")
    DrugSku selectByIdForUpdate(@Param("skuId") Long skuId);

    @Update("UPDATE drug_sku SET stock_quantity = stock_quantity + #{quantity}, version = version + 1 WHERE id = #{skuId} AND deleted = 0")
    int manualIncreaseStock(@Param("skuId") Long skuId, @Param("quantity") Integer quantity);

    @Update("UPDATE drug_sku SET stock_quantity = stock_quantity - #{quantity}, version = version + 1 WHERE id = #{skuId} AND deleted = 0 AND stock_quantity - locked_quantity >= #{quantity}")
    int manualDecreaseStock(@Param("skuId") Long skuId, @Param("quantity") Integer quantity);
    /** 在库存充足时原子扣减库存，返回 1 表示扣减成功。 */
    @Update("UPDATE drug_sku SET stock_quantity = stock_quantity - #{quantity}, "
            + "sales_count = COALESCE(sales_count, 0) + #{quantity}, version = version + 1 "
            + "WHERE id = #{skuId} AND status = 1 AND deleted = 0 "
            + "AND stock_quantity - locked_quantity >= #{quantity}")
    int deductStock(@Param("skuId") Long skuId, @Param("quantity") Integer quantity);

    /** 退款时归还库存并回退销量，销量最低保持为 0。 */
    @Update("UPDATE drug_sku SET stock_quantity = stock_quantity + #{quantity}, "
            + "sales_count = GREATEST(COALESCE(sales_count, 0) - #{quantity}, 0), version = version + 1 "
            + "WHERE id = #{skuId} AND deleted = 0")
    int restoreStock(@Param("skuId") Long skuId, @Param("quantity") Integer quantity);
}
