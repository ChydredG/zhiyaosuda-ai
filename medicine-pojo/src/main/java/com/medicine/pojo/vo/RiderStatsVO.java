package com.medicine.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 骑手本人任务统计。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RiderStatsVO {
    private Long completedToday;
    private Long activeTaskCount;
    private Long exceptionTaskCount;
}
