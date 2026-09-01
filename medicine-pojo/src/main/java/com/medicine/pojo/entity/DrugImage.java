package com.medicine.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("drug_image")
public class DrugImage implements IdentifiableEntity {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long spuId;
    private Long skuId;
    @TableField(select = false)
    private byte[] imageData;
    private String contentType;
    private String originalName;
    private Long fileSize;
    private String imageType;
    private Integer sort;
    private LocalDateTime createTime;
}
