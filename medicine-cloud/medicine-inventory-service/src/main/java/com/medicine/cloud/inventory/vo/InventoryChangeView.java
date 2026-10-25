package com.medicine.cloud.inventory.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class InventoryChangeView {
    private Long id;
    private Long skuId;
    private String skuCode;
    private String drugName;
    private String specification;
    private String changeType;
    private Integer changeQuantity;
    private String businessKey;
    private String operatorType;
    private Long operatorId;
    private String reason;
    private LocalDateTime createTime;
    private Boolean catalogUnavailable;
}
