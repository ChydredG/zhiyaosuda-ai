package com.medicine.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.medicine.pojo.dto.OrderCreateDTO;
import com.medicine.pojo.entity.Orders;
import com.medicine.pojo.vo.OrderPreviewVO;
import com.medicine.pojo.vo.OrdersVO;
import com.medicine.pojo.vo.PageVO;

/** 订单结算、模拟支付、退款和配送状态流转服务。 */
public interface OrdersService extends IService<Orders> {
    /** 预览当前用户选中的购物车商品和实时金额，不产生订单。 */
    OrderPreviewVO preview(Long userId);
    /** 创建订单、完成模拟付款并锁定库存。 */
    OrdersVO createOrder(Long userId, OrderCreateDTO dto);
    /** 分页查询当前用户自己的订单。 */
    PageVO<OrdersVO> listUserOrders(Long userId, long current, long size, String status);
    /** 查询当前用户拥有的订单详情。 */
    OrdersVO getUserOrder(Long userId, Long orderId);
    /** 用户对尚未配送的已付款订单发起全额模拟退款。 */
    OrdersVO refundUserOrder(Long userId, Long orderId, String reason);
    /** 管理端按关键字和状态分页查询全部订单。 */
    PageVO<OrdersVO> listAdminOrders(long current, long size, String keyword, String status);
    /** 管理端查询订单详情。 */
    OrdersVO getAdminOrder(Long orderId);
    /** 将待处理订单推进为备货中。 */
    OrdersVO startPreparing(Long orderId);
    /** 为备货中订单指派空闲骑手，并开始配送。 */
    OrdersVO assignRider(Long orderId, Long riderId);
    /** 完成配送，正式扣减库存并释放骑手。 */
    OrdersVO completeOrder(Long orderId);
    /** 管理员对尚未配送的订单执行全额模拟退款。 */
    OrdersVO refundAdminOrder(Long orderId, String reason);
}
