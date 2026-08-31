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
public class ShoppingCartVO {
    private Long id;
    private Long userId;
    private Long skuId;
    private Integer quantity;
    private Integer selected;
    private String source;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
