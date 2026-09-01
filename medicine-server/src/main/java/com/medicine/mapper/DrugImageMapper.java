package com.medicine.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.pojo.entity.DrugImage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface DrugImageMapper extends BaseMapper<DrugImage> {

    @Select("SELECT id, spu_id, sku_id, image_data, content_type, original_name, file_size, "
            + "image_type, sort, create_time FROM drug_image WHERE id = #{id}")
    DrugImage selectWithDataById(@Param("id") Long id);
}
