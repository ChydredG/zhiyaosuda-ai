package com.medicine.controller.admin;

import com.medicine.common.result.Result;
import com.medicine.pojo.dto.RiderAssignDTO;
import com.medicine.pojo.vo.RiderOrderVO;
import com.medicine.service.RiderDeliveryService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/** 管理员为订单指派骑手的业务接口。 */
@RestController
@RequestMapping("/api/admin/orders")
public class OrderRiderAssignmentController {
    private final RiderDeliveryService deliveryService;

    public OrderRiderAssignmentController(RiderDeliveryService deliveryService) {
        this.deliveryService = deliveryService;
    }

    /** 为指定订单建立骑手配送任务。 */
    @PostMapping("/{orderId}/assign-rider")
    public Result<RiderOrderVO> assign(@PathVariable Long orderId, @Valid @RequestBody RiderAssignDTO dto) {
        return Result.success(deliveryService.assign(orderId, dto.getRiderId()));
    }
}
