package com.medicine.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.pojo.entity.DrugImage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface DrugImageMapper extends BaseMapper<DrugImage> {

    // MyBatis-Plus 的 `@TableField(select = false)`会把类中的某属性在select时排除在外，所以需要重新指定所有完整元素
    @Select("SELECT id, spu_id, sku_id, image_data, content_type, original_name, file_size, "
            + "image_type, sort, create_time FROM drug_image WHERE id = #{id}")
    DrugImage selectWithDataById(@Param("id") Long id);
}
