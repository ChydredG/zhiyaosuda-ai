package com.medicine.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartAddDTO {
    @NotNull(message = "请选择药品规格")
    private Long skuId;
    @NotNull(message = "请输入购买数量")
    @Min(value = 1, message = "购买数量不能小于 1")
    private Integer quantity;
}
