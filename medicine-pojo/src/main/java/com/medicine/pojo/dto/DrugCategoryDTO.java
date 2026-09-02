package com.medicine.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DrugCategoryDTO {
    private Long parentId;
    @NotBlank(message = "请输入分类名称")
    private String name;
    @NotBlank(message = "请输入分类编码")
    private String code;
    private String iconUrl;
    private String description;
    @Min(value = 0, message = "排序不能小于 0")
    private Integer sort;
    @Min(value = 0, message = "分类状态不合法")
    @Max(value = 1, message = "分类状态不合法")
    private Integer status;
}
