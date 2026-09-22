package com.medicine.controller.user;

import com.medicine.common.result.Result;
import com.medicine.interceptor.UserAuthInterceptor;
import com.medicine.pojo.dto.OrderCreateDTO;
import com.medicine.pojo.dto.OrderRefundDTO;
import com.medicine.pojo.vo.OrderPreviewVO;
import com.medicine.pojo.vo.OrdersVO;
import com.medicine.pojo.vo.PageVO;
import com.medicine.service.OrdersService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/** 当前登录用户的订单查询、创建和退款接口。 */
@RestController
@RequestMapping("/api/user/orders")
public class UserOrderController {
    private final OrdersService ordersService;

    public UserOrderController(OrdersService ordersService) {
        this.ordersService = ordersService;
    }

    /** 计算已选购物车的实时价格和配送费，不创建订单。 */
    @PostMapping("/preview")
    public Result<OrderPreviewVO> preview(
            @RequestAttribute(UserAuthInterceptor.USER_ID_ATTRIBUTE) Long userId) {
        return Result.success(ordersService.preview(userId));
    }

    /** 确认订单并自动完成模拟付款。 */
    @PostMapping
    public Result<OrdersVO> create(
            @RequestAttribute(UserAuthInterceptor.USER_ID_ATTRIBUTE) Long userId,
            @Valid @RequestBody OrderCreateDTO dto) {
        return Result.success(ordersService.createOrder(userId, dto));
    }

    /** 分页查询当前用户自己的订单。 */
    @GetMapping
    public Result<PageVO<OrdersVO>> list(
            @RequestAttribute(UserAuthInterceptor.USER_ID_ATTRIBUTE) Long userId,
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String status) {
        return Result.success(ordersService.listUserOrders(userId, current, size, status));
    }

    /** 查询当前用户拥有的单个订单详情。 */
    @GetMapping("/{orderId}")
    public Result<OrdersVO> detail(
            @RequestAttribute(UserAuthInterceptor.USER_ID_ATTRIBUTE) Long userId,
            @PathVariable Long orderId) {
        return Result.success(ordersService.getUserOrder(userId, orderId));
    }

    /** 对待处理或备货中的订单执行全额模拟退款。 */
    @PostMapping("/{orderId}/refund")
    public Result<OrdersVO> refund(
            @RequestAttribute(UserAuthInterceptor.USER_ID_ATTRIBUTE) Long userId,
            @PathVariable Long orderId,
            @Valid @RequestBody OrderRefundDTO dto) {
        return Result.success(ordersService.refundUserOrder(userId, orderId, dto.getReason()));
    }
}
