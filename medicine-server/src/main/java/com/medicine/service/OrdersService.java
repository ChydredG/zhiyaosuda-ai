package com.medicine.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.medicine.pojo.entity.Orders;
import com.medicine.pojo.dto.OrderSubmitDTO;
import com.medicine.pojo.vo.OrderPreviewVO;
import com.medicine.pojo.vo.PageVO;
import com.medicine.pojo.vo.UserOrderVO;

import java.util.List;

public interface OrdersService extends IService<Orders> {
    /** 重新校验购物车并返回可信的结算金额。 */
    OrderPreviewVO preview(Long userId);
    /** 创建订单并完成模拟支付。 */
    UserOrderVO submit(Long userId, OrderSubmitDTO dto);
    /** 查询当前用户的全部订单。 */
    List<UserOrderVO> listByUser(Long userId, String status);
    /** 分页查询当前用户的订单。 */
    PageVO<UserOrderVO> pageByUser(Long userId, long current, long size, String status);
    /** 查询当前用户自己的订单详情。 */
    UserOrderVO detailByUser(Long userId, Long orderId);
    /** 管理端按关键字和状态分页查询订单。 */
    PageVO<UserOrderVO> adminPage(long current, long size, String keyword, String status);
    /** 管理端查询订单详情。 */
    UserOrderVO adminDetail(Long orderId);
    /** 管理员将待处理订单推进到备货中。 */
    UserOrderVO prepare(Long orderId);
    /** 用户取消尚未配送的订单，并自动完成模拟退款和回库。 */
    UserOrderVO cancelByUser(Long userId, Long orderId, String reason);
    /** 管理员对未配送订单执行模拟退款。 */
    UserOrderVO refund(Long orderId, String reason);
}
