package com.medicine.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DrugImageVO {
    private Long id;
    private Long spuId;
    private Long skuId;
    private String contentUrl;
    private String contentType;
    private String originalName;
    private Long fileSize;
    private String imageType;
    private Integer sort;
    private LocalDateTime createTime;
}
