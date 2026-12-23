package com.medicine.cloud.contract.order;

/** 仅供本人查询。服务之间不传递收货资料、支付流水、明细或原始订单号。 */
public final class OrderDigest {
    public Long id;
    public String suffix;
    public String status;
    public String delivery;
    public boolean refunded;
    public String updated;

    public static final class Query {
        public Long userId;
        public Long orderId;
    }
}
