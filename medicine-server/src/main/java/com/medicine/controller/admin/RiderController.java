package com.medicine.controller.admin;

import com.medicine.common.result.Result;
import com.medicine.pojo.dto.RiderDTO;
import com.medicine.pojo.dto.RiderStatusDTO;
import com.medicine.pojo.vo.PageVO;
import com.medicine.pojo.vo.RiderVO;
import com.medicine.service.RiderService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/** 管理端骑手资料和工作状态接口。 */
@RestController
@RequestMapping("/api/admin/riders")
public class RiderController {
    private final RiderService riderService;

    public RiderController(RiderService riderService) {
        this.riderService = riderService;
    }

    /**
     * 获取骑手列表
     * @param current
     * @param size
     * @param keyword
     * @param status
     * @return
     */
    /** 分页查询骑手，支持关键字和状态筛选。 */
    @GetMapping
    public Result<PageVO<RiderVO>> list(@RequestParam(defaultValue = "1") long current,
                                        @RequestParam(defaultValue = "20") long size,
                                        @RequestParam(required = false) String keyword,
                                        @RequestParam(required = false) String status) {
        return Result.success(riderService.listRiders(current, size, keyword, status));
    }

    /** 新增骑手，后端自动生成骑手编号并设为空闲。 */
    @PostMapping
    public Result<RiderVO> create(@Valid @RequestBody RiderDTO dto) {
        return Result.success(riderService.createRider(dto));
    }

    /** 编辑非配送中骑手的姓名和手机号。 */
    @PutMapping("/{riderId}")
    public Result<RiderVO> update(@PathVariable Long riderId, @Valid @RequestBody RiderDTO dto) {
        return Result.success(riderService.updateRider(riderId, dto));
    }

    /** 切换非配送中骑手的空闲、离线或禁用状态。 */
    @PutMapping("/{riderId}/status")
    public Result<RiderVO> updateStatus(@PathVariable Long riderId,
                                        @Valid @RequestBody RiderStatusDTO dto) {
        return Result.success(riderService.updateStatus(riderId, dto.getStatus()));
    }
}
