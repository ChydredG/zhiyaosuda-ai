package com.medicine.pojo.dto;

import lombok.Data;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

/** 管理员人工调整 SKU 库存请求。 */
@Data
public class InventoryAdjustDTO {
    @NotNull(message = "请选择SKU")
    private Long skuId;
    @NotBlank(message = "请选择调整类型")
    @Pattern(regexp = "IN|OUT", message = "调整类型只能是IN或OUT")
    private String operation;
    @NotNull(message = "请填写调整数量")
    @Min(value = 1, message = "调整数量必须大于0")
    private Integer quantity;
    @NotBlank(message = "请填写调整原因")
    @Size(max = 500, message = "调整原因不能超过500个字符")
    private String reason;
}
