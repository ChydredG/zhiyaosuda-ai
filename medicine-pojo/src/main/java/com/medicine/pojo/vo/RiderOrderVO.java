package com.medicine.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** 骑手端配送任务视图，隐藏订单中与配送无关的内部字段。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RiderOrderVO {
    /** 订单 ID。 */
    private Long id;
    /** 订单编号。 */
    private String orderNo;
    /** 配送状态：WAITING_ACCEPT、WAITING_PICKUP、DELIVERING、COMPLETED、EXCEPTION。 */
    private String status;
    /** 取货门店名称。 */
    private String storeName;
    /** 取货门店地址。 */
    private String storeAddress;
    /** 收货人姓名。 */
    private String consignee;
    /** 收货人联系电话。 */
    private String phone;
    /** 收货地址快照。 */
    private String address;
    /** 配送距离；尚未接入地图时为空。 */
    private String distance;
    /** 配送费。 */
    private BigDecimal deliveryFee;
    /** 预计送达时间的展示文本。 */
    private String expectedTime;
    /** 用户配送备注。 */
    private String remark;
    /** 配送异常原因。 */
    private String exceptionReason;
    /** 骑手被指派时间。 */
    private LocalDateTime assignedTime;
    /** 配送状态变化轨迹。 */
    private List<DeliveryEventVO> events;
    /** 药品明细。 */
    private List<RiderOrderItemVO> items;
}
