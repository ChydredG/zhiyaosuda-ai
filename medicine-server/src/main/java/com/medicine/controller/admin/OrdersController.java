package com.medicine.controller.admin;

import com.medicine.common.result.Result;
import com.medicine.pojo.dto.OrderRefundDTO;
import com.medicine.pojo.vo.PageVO;
import com.medicine.pojo.vo.UserOrderVO;
import com.medicine.service.OrdersService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/** 管理端订单查询和退款接口。 */
@RestController
@RequestMapping("/api/admin/orders")
public class OrdersController {
    private final OrdersService ordersService;

    public OrdersController(OrdersService ordersService) {
        this.ordersService = ordersService;
    }

    /** 按订单号、收货人、手机号和状态分页查询订单。 */
    @GetMapping("/page")
    public Result<PageVO<UserOrderVO>> page(@RequestParam(defaultValue = "1") long current,
                                            @RequestParam(defaultValue = "20") long size,
                                            @RequestParam(required = false) String keyword,
                                            @RequestParam(required = false) String status) {
        return Result.success(ordersService.adminPage(current, size, keyword, status));
    }

    /** 查询订单完整详情。 */
    @GetMapping("/{id}")
    public Result<UserOrderVO> detail(@PathVariable Long id) {
        return Result.success(ordersService.adminDetail(id));
    }

    /** 将待处理订单推进到备货中，之后才能指派骑手。 */
    @PostMapping("/{id}/prepare")
    public Result<UserOrderVO> prepare(@PathVariable Long id) {
        return Result.success(ordersService.prepare(id));
    }

    /** 对未进入配送的订单执行模拟退款。 */
    @PostMapping("/{id}/refund")
    public Result<UserOrderVO> refund(@PathVariable Long id, @Valid @RequestBody OrderRefundDTO dto) {
        return Result.success(ordersService.refund(id, dto.getReason()));
    }
}
