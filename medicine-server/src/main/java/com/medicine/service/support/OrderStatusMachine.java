package com.medicine.service.support;

import com.medicine.common.exception.BusinessException;
import com.medicine.pojo.entity.Orders;

import java.util.Arrays;

/** 集中维护订单业务状态的可执行动作，避免各端产生互相矛盾的状态判断。 */
public final class OrderStatusMachine {
    private OrderStatusMachine() {
    }

    public static void requireCanPrepare(Orders order) {
        requireStatus(order, "ORDER_CANNOT_PREPARE", "只有待处理订单可以开始备货", "PENDING_PROCESSING");
    }

    public static void requireCanCancel(Orders order) {
        if (order.getRiderId() != null || order.getDeliveryStatus() != null) {
            throw new BusinessException("ORDER_ALREADY_DELIVERING", "订单已进入配送流程，不能取消");
        }
        requireStatus(order, "ORDER_CANNOT_CANCEL", "当前订单状态不能取消", "PENDING_PROCESSING", "PREPARING");
    }

    public static void requireCanAssign(Orders order) {
        if ("EXCEPTION".equals(order.getDeliveryStatus())
                && Arrays.asList("PREPARING", "DELIVERING").contains(order.getStatus())) {
            return;
        }
        requireStatus(order, "ORDER_CANNOT_ASSIGN", "只有备货中的订单可以指派骑手", "PREPARING");
    }

    private static void requireStatus(Orders order, String code, String message, String... allowed) {
        if (!Arrays.asList(allowed).contains(order.getStatus())) {
            throw new BusinessException(code, message);
        }
    }
}
