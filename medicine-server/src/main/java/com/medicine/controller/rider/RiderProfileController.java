package com.medicine.controller.rider;

import com.medicine.common.result.Result;
import com.medicine.interceptor.RiderAuthInterceptor;
import com.medicine.pojo.vo.RiderVO;
import com.medicine.pojo.vo.RiderStatsVO;
import com.medicine.pojo.dto.RiderWorkStatusDTO;
import com.medicine.service.RiderAuthService;
import com.medicine.service.RiderDeliveryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

import javax.validation.Valid;

/** 与骑手前端 `/profile` 地址对应的本人资料接口。 */
@RestController
@RequestMapping("/api/rider/profile")
public class RiderProfileController {
    private final RiderAuthService riderAuthService;
    private final RiderDeliveryService riderDeliveryService;

    public RiderProfileController(RiderAuthService riderAuthService, RiderDeliveryService riderDeliveryService) {
        this.riderAuthService = riderAuthService;
        this.riderDeliveryService = riderDeliveryService;
    }

    /** 返回当前骑手资料，骑手 ID 只从认证上下文中取得。 */
    @GetMapping
    public Result<RiderVO> profile(@RequestAttribute(RiderAuthInterceptor.RIDER_ID_ATTRIBUTE) Long riderId) {
        return Result.success(riderAuthService.getCurrentRider(riderId));
    }

    /** 返回当前骑手的真实任务统计。 */
    @GetMapping("/stats")
    public Result<RiderStatsVO> stats(@RequestAttribute(RiderAuthInterceptor.RIDER_ID_ATTRIBUTE) Long riderId) {
        return Result.success(riderDeliveryService.stats(riderId));
    }

    /** 切换可接单或离线状态，有活动任务时不允许离线。 */
    @PutMapping("/work-status")
    public Result<RiderVO> updateWorkStatus(
            @RequestAttribute(RiderAuthInterceptor.RIDER_ID_ATTRIBUTE) Long riderId,
            @Valid @RequestBody RiderWorkStatusDTO dto) {
        return Result.success(riderDeliveryService.updateWorkStatus(riderId, dto.getWorkStatus()));
    }
}
