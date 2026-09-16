package com.medicine.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.pojo.entity.DrugSku;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface DrugSkuMapper extends BaseMapper<DrugSku> {
    /** 在库存充足时原子扣减库存，返回 1 表示扣减成功。 */
    @Update("UPDATE drug_sku SET stock_quantity = stock_quantity - #{quantity}, sales_count = sales_count + #{quantity} "
            + "WHERE id = #{skuId} AND status = 1 AND deleted = 0 "
            + "AND stock_quantity - locked_quantity >= #{quantity}")
    int deductStock(@Param("skuId") Long skuId, @Param("quantity") Integer quantity);

    /** 退款时归还库存并回退销量，销量最低保持为 0。 */
    @Update("UPDATE drug_sku SET stock_quantity = stock_quantity + #{quantity}, "
            + "sales_count = GREATEST(sales_count - #{quantity}, 0) WHERE id = #{skuId}")
    int restoreStock(@Param("skuId") Long skuId, @Param("quantity") Integer quantity);
}
