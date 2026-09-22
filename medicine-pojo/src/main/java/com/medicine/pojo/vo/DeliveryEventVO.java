package com.medicine.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** 骑手端和管理端展示的配送轨迹事件。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeliveryEventVO {
    /** 配送事件类型。 */
    private String eventType;
    /** 事件说明。 */
    private String reason;
    /** 事件发生时间。 */
    private LocalDateTime createTime;
}
