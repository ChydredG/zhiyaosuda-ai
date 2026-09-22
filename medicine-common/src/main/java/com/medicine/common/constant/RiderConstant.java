package com.medicine.common.constant;

/** 骑手工作状态常量。 */
public final class RiderConstant {
    /** 在线空闲，可以被指派。 */
    public static final String AVAILABLE = "AVAILABLE";
    /** 已被订单占用，不能重复指派。 */
    public static final String DELIVERING = "DELIVERING";
    /** 临时离线，不参与指派。 */
    public static final String OFFLINE = "OFFLINE";
    /** 已禁用，不参与指派。 */
    public static final String DISABLED = "DISABLED";

    private RiderConstant() {
    }
}
