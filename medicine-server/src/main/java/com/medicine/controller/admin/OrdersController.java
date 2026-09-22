package com.medicine.controller.admin;

import com.medicine.common.result.Result;
import com.medicine.pojo.dto.OrderAssignRiderDTO;
import com.medicine.pojo.dto.OrderRefundDTO;
import com.medicine.pojo.vo.OrdersVO;
import com.medicine.pojo.vo.PageVO;
import com.medicine.service.OrdersService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/** 管理端订单查询及受控状态动作接口。 */
@RestController
@RequestMapping("/api/admin/orders")
public class OrdersController {
    private final OrdersService ordersService;

    public OrdersController(OrdersService ordersService) {
        this.ordersService = ordersService;
    }

    /** 按订单号、收货人、手机号或状态分页筛选订单。 */
    @GetMapping
    public Result<PageVO<OrdersVO>> list(@RequestParam(defaultValue = "1") long current,
                                         @RequestParam(defaultValue = "10") long size,
                                         @RequestParam(required = false) String keyword,
                                         @RequestParam(required = false) String status) {
        return Result.success(ordersService.listAdminOrders(current, size, keyword, status));
    }

    /** 查看订单、支付、商品、退款和骑手快照。 */
    @GetMapping("/{orderId}")
    public Result<OrdersVO> detail(@PathVariable Long orderId) {
        return Result.success(ordersService.getAdminOrder(orderId));
    }

    /** 将待处理订单推进到备货中。 */
    @PostMapping("/{orderId}/prepare")
    public Result<OrdersVO> prepare(@PathVariable Long orderId) {
        return Result.success(ordersService.startPreparing(orderId));
    }

    /** 为备货中的订单指派空闲骑手并开始配送。 */
    @PostMapping("/{orderId}/assign-rider")
    public Result<OrdersVO> assignRider(@PathVariable Long orderId,
                                        @Valid @RequestBody OrderAssignRiderDTO dto) {
        return Result.success(ordersService.assignRider(orderId, dto.getRiderId()));
    }

    /** 确认送达、扣减库存并释放骑手。 */
    @PostMapping("/{orderId}/complete")
    public Result<OrdersVO> complete(@PathVariable Long orderId) {
        return Result.success(ordersService.completeOrder(orderId));
    }

    /** 对尚未开始配送的订单执行全额模拟退款。 */
    @PostMapping("/{orderId}/refund")
    public Result<OrdersVO> refund(@PathVariable Long orderId,
                                   @Valid @RequestBody OrderRefundDTO dto) {
        return Result.success(ordersService.refundAdminOrder(orderId, dto.getReason()));
    }
}
