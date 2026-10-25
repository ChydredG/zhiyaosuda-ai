package com.medicine.cloud.delivery.vo;

import lombok.Data;

@Data
public class DeliveryStatsView {
    private Long availableRiderCount;
    private Long busyRiderCount;
    private Long exceptionOrderCount;
}
