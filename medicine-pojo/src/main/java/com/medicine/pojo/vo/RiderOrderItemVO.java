package com.medicine.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 骑手订单详情中的药品快照。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RiderOrderItemVO {
    /** 药品名称。 */
    private String name;
    /** 药品规格。 */
    private String specification;
    /** 配送数量。 */
    private Integer quantity;
}
