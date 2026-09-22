package com.medicine.common.constant;

/** 订单和模拟支付状态常量，避免业务代码散落字符串字面量。 */
public final class OrderConstant {
    /** 用户已付款，等待管理员处理。 */
    public static final String PENDING_PROCESSING = "PENDING_PROCESSING";
    /** 药房正在备货。 */
    public static final String PREPARING = "PREPARING";
    /** 已指派骑手，正在配送。 */
    public static final String DELIVERING = "DELIVERING";
    /** 已送达并完成真实库存扣减。 */
    public static final String COMPLETED = "COMPLETED";
    /** 配送前已完成全额退款。 */
    public static final String REFUNDED = "REFUNDED";
    /** 已模拟付款。 */
    public static final String PAY_STATUS_PAID = "PAID";
    /** 已模拟退款。 */
    public static final String PAY_STATUS_REFUNDED = "REFUNDED";
    /** 演示用支付方式，不代表真实资金渠道。 */
    public static final String PAY_METHOD_MOCK = "MOCK";

    private OrderConstant() {
    }
}
