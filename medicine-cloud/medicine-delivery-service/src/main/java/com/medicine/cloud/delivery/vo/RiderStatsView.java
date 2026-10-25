package com.medicine.cloud.delivery.vo;

import lombok.Data;

@Data
public class RiderStatsView {
    private Long activeCount;
    private Long completedToday;
    private Long exceptionCount;
}
