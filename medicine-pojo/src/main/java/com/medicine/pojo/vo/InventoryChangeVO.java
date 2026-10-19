package com.medicine.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** 管理端库存流水展示对象。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InventoryChangeVO {
    private Long id;
    private Long skuId;
    private String skuCode;
    private String drugName;
    private Long orderId;
    private String changeType;
    private Integer changeQuantity;
    private String operatorType;
    private Long operatorId;
    private String reason;
    private LocalDateTime createTime;
}
