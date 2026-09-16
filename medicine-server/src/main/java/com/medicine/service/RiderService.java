package com.medicine.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.medicine.pojo.entity.Rider;

/** 骑手账号基础业务接口。 */
public interface RiderService extends IService<Rider> {
    /** 根据登录手机号查询未逻辑删除的骑手。 */
    Rider findByPhone(String phone);
}
