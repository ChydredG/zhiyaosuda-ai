package com.medicine.controller.rider;

import com.medicine.common.result.Result;
import com.medicine.interceptor.RiderAuthInterceptor;
import com.medicine.pojo.vo.RiderVO;
import com.medicine.service.RiderAuthService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 与骑手前端 `/profile` 地址对应的本人资料接口。 */
@RestController
@RequestMapping("/api/rider/profile")
public class RiderProfileController {
    private final RiderAuthService riderAuthService;

    public RiderProfileController(RiderAuthService riderAuthService) {
        this.riderAuthService = riderAuthService;
    }

    /** 返回当前骑手资料，骑手 ID 只从认证上下文中取得。 */
    @GetMapping
    public Result<RiderVO> profile(@RequestAttribute(RiderAuthInterceptor.RIDER_ID_ATTRIBUTE) Long riderId) {
        return Result.success(riderAuthService.getCurrentRider(riderId));
    }
}
