package com.medicine.cloud.catalog.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CategoryView {
    private Long id;
    private Long parentId;
    private String name;
    private String code;
    private String iconUrl;
    private String description;
    private Integer sort;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
