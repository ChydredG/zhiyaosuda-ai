package com.medicine.service;

import com.medicine.pojo.vo.RiderOrderVO;
import com.medicine.pojo.vo.RiderVO;
import com.medicine.pojo.vo.RiderStatsVO;

import java.util.List;

/** 骑手配送任务及订单状态流转业务接口。 */
public interface RiderDeliveryService {
    /** 管理员为订单指派可用骑手。 */
    RiderOrderVO assign(Long orderId, Long riderId);
    /** 查询某骑手自己的任务列表，可按配送状态筛选。 */
    List<RiderOrderVO> list(Long riderId, String status);
    /** 查询某骑手自己的单个配送任务。 */
    RiderOrderVO detail(Long riderId, Long orderId);
    /** 骑手接受管理员新指派的任务。 */
    RiderOrderVO accept(Long riderId, Long orderId);
    /** 骑手拒绝尚未接受的任务并释放指派关系。 */
    void reject(Long riderId, Long orderId, String reason);
    /** 骑手确认已核对药品并完成取货。 */
    RiderOrderVO pickup(Long riderId, Long orderId);
    /** 骑手确认已经把订单送达收货人。 */
    RiderOrderVO complete(Long riderId, Long orderId);
    /** 骑手上报无法正常配送的异常原因。 */
    RiderOrderVO reportException(Long riderId, Long orderId, String reason);
    /** 骑手主动切换可接单或离线状态。 */
    RiderVO updateWorkStatus(Long riderId, String workStatus);
    /** 查询骑手今日完成量和当前任务数量。 */
    RiderStatsVO stats(Long riderId);
}
