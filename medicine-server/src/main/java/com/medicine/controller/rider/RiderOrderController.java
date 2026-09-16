package com.medicine.controller.rider;

import com.medicine.common.result.Result;
import com.medicine.interceptor.RiderAuthInterceptor;
import com.medicine.pojo.dto.RiderExceptionDTO;
import com.medicine.pojo.dto.RiderRejectDTO;
import com.medicine.pojo.vo.RiderOrderVO;
import com.medicine.service.RiderDeliveryService;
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

/** 骑手查看本人任务并更新配送状态的接口。 */
@RestController
@RequestMapping("/api/rider/orders")
public class RiderOrderController {
    private final RiderDeliveryService deliveryService;

    public RiderOrderController(RiderDeliveryService deliveryService) {
        this.deliveryService = deliveryService;
    }

    /** 查询当前骑手任务列表，可选配送状态过滤。 */
    @GetMapping
    public Result<List<RiderOrderVO>> list(
            @RequestAttribute(RiderAuthInterceptor.RIDER_ID_ATTRIBUTE) Long riderId,
            @RequestParam(required = false) String status) {
        return Result.success(deliveryService.list(riderId, status));
    }

    /** 查询当前骑手自己的配送任务详情。 */
    @GetMapping("/{id}")
    public Result<RiderOrderVO> detail(
            @RequestAttribute(RiderAuthInterceptor.RIDER_ID_ATTRIBUTE) Long riderId,
            @PathVariable Long id) {
        return Result.success(deliveryService.detail(riderId, id));
    }

    /** 接受管理员新指派的配送任务。 */
    @PostMapping("/{id}/accept")
    public Result<RiderOrderVO> accept(
            @RequestAttribute(RiderAuthInterceptor.RIDER_ID_ATTRIBUTE) Long riderId,
            @PathVariable Long id) {
        return Result.success(deliveryService.accept(riderId, id));
    }

    /** 拒绝尚未接受的配送任务并说明原因。 */
    @PostMapping("/{id}/reject")
    public Result<Void> reject(
            @RequestAttribute(RiderAuthInterceptor.RIDER_ID_ATTRIBUTE) Long riderId,
            @PathVariable Long id,
            @Valid @RequestBody RiderRejectDTO dto) {
        deliveryService.reject(riderId, id, dto.getReason());
        return Result.success();
    }

    /** 确认取货并开始配送。 */
    @PostMapping("/{id}/pickup")
    public Result<RiderOrderVO> pickup(
            @RequestAttribute(RiderAuthInterceptor.RIDER_ID_ATTRIBUTE) Long riderId,
            @PathVariable Long id) {
        return Result.success(deliveryService.pickup(riderId, id));
    }

    /** 确认订单已送达。 */
    @PostMapping("/{id}/complete")
    public Result<RiderOrderVO> complete(
            @RequestAttribute(RiderAuthInterceptor.RIDER_ID_ATTRIBUTE) Long riderId,
            @PathVariable Long id) {
        return Result.success(deliveryService.complete(riderId, id));
    }

    /** 上报配送异常，等待管理员处理。 */
    @PostMapping("/{id}/exception")
    public Result<RiderOrderVO> reportException(
            @RequestAttribute(RiderAuthInterceptor.RIDER_ID_ATTRIBUTE) Long riderId,
            @PathVariable Long id,
            @Valid @RequestBody RiderExceptionDTO dto) {
        return Result.success(deliveryService.reportException(riderId, id, dto.getReason()));
    }
}
