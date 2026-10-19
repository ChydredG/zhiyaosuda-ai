package com.medicine.controller.user;

import com.medicine.common.result.Result;
import com.medicine.interceptor.UserAuthInterceptor;
import com.medicine.pojo.dto.OrderSubmitDTO;
import com.medicine.pojo.dto.OrderCancelDTO;
import com.medicine.pojo.vo.OrderPreviewVO;
import com.medicine.pojo.vo.PageVO;
import com.medicine.pojo.vo.UserOrderVO;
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
import java.util.List;

/** 用户结算和订单中心接口。 */
@RestController
@RequestMapping("/api/user/orders")
public class UserOrderController {
    private final OrdersService ordersService;

    public UserOrderController(OrdersService ordersService) {
        this.ordersService = ordersService;
    }

    /** 返回当前购物车选中商品的实时结算预览。 */
    @GetMapping("/preview")
    public Result<OrderPreviewVO> preview(@RequestAttribute(UserAuthInterceptor.USER_ID_ATTRIBUTE) Long userId) {
        return Result.success(ordersService.preview(userId));
    }

    /** 创建订单并按演示规则自动完成付款。 */
    @PostMapping
    public Result<UserOrderVO> submit(@RequestAttribute(UserAuthInterceptor.USER_ID_ATTRIBUTE) Long userId,
                                      @Valid @RequestBody OrderSubmitDTO dto) {
        return Result.success(ordersService.submit(userId, dto));
    }

    /** 返回当前用户的订单列表。 */
    @GetMapping
    public Result<List<UserOrderVO>> list(@RequestAttribute(UserAuthInterceptor.USER_ID_ATTRIBUTE) Long userId,
                                          @RequestParam(required = false) String status) {
        return Result.success(ordersService.listByUser(userId, status));
    }

    /** 分页返回当前用户的订单，供订单中心使用。 */
    @GetMapping("/page")
    public Result<PageVO<UserOrderVO>> page(@RequestAttribute(UserAuthInterceptor.USER_ID_ATTRIBUTE) Long userId,
                                             @RequestParam(defaultValue = "1") long current,
                                             @RequestParam(defaultValue = "10") long size,
                                             @RequestParam(required = false) String status) {
        return Result.success(ordersService.pageByUser(userId, current, size, status));
    }

    /** 返回当前用户自己的订单详情。 */
    @GetMapping("/{id}")
    public Result<UserOrderVO> detail(@RequestAttribute(UserAuthInterceptor.USER_ID_ATTRIBUTE) Long userId,
                                      @PathVariable Long id) {
        return Result.success(ordersService.detailByUser(userId, id));
    }

    /** 取消尚未进入配送的订单，并完成模拟退款。 */
    @PostMapping("/{id}/cancel")
    public Result<UserOrderVO> cancel(@RequestAttribute(UserAuthInterceptor.USER_ID_ATTRIBUTE) Long userId,
                                      @PathVariable Long id,
                                      @Valid @RequestBody OrderCancelDTO dto) {
        return Result.success(ordersService.cancelByUser(userId, id, dto.getReason()));
    }
}
