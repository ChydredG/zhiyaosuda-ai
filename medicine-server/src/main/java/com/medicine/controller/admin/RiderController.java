package com.medicine.controller.admin;

import com.medicine.controller.common.BaseCrudController;
import com.medicine.pojo.dto.RiderDTO;
import com.medicine.pojo.entity.Rider;
import com.medicine.pojo.vo.RiderVO;
import com.medicine.service.RiderService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 管理端骑手新增、查询、分页、修改和删除接口。 */
@RestController
@RequestMapping("/api/admin/riders")
public class RiderController extends BaseCrudController<Rider, RiderDTO, RiderVO> {
    public RiderController(RiderService service) {
        super(service, Rider.class, RiderVO.class);
    }
}
