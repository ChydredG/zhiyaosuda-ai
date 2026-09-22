package com.medicine.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.medicine.pojo.dto.RiderDTO;
import com.medicine.pojo.entity.Rider;
import com.medicine.pojo.vo.PageVO;
import com.medicine.pojo.vo.RiderVO;

/** 骑手资料与工作状态管理服务。 */
public interface RiderService extends IService<Rider> {
    /** 分页查询骑手，可按编号、姓名、手机号和状态筛选。 */
    PageVO<RiderVO> listRiders(long current, long size, String keyword, String status);
    /** 创建骑手，新骑手默认处于 AVAILABLE。 */
    RiderVO createRider(RiderDTO dto);
    /** 修改非配送中骑手的姓名和手机号。 */
    RiderVO updateRider(Long riderId, RiderDTO dto);
    /** 手动切换非配送中骑手的空闲、离线或禁用状态。 */
    RiderVO updateStatus(Long riderId, String status);
}
