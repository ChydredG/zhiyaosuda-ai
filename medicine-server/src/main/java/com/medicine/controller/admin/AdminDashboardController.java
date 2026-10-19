package com.medicine.controller.admin;

import com.medicine.common.result.Result;
import com.medicine.pojo.vo.AdminDashboardVO;
import com.medicine.service.AdminDashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 管理端工作台数据接口。 */
@RestController
@RequestMapping("/api/admin/dashboard")
public class AdminDashboardController {
    private final AdminDashboardService dashboardService;

    public AdminDashboardController(AdminDashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/overview")
    public Result<AdminDashboardVO> overview() {
        return Result.success(dashboardService.overview());
    }
}
