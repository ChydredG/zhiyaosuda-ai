package com.medicine.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.medicine.mapper.RiderMapper;
import com.medicine.pojo.entity.Rider;
import com.medicine.service.RiderService;
import org.springframework.stereotype.Service;

/** 骑手账号基础业务实现。 */
@Service
public class RiderServiceImpl extends ServiceImpl<RiderMapper, Rider> implements RiderService {
    private final RiderMapper riderMapper;

    /** 注入骑手持久层以支持带行锁的业务查询。 */
    public RiderServiceImpl(RiderMapper riderMapper) {
        this.riderMapper = riderMapper;
    }

    /**
     * 根据手机号查找骑手，用于登录校验和避免手机号重复登记。
     */
    @Override
    public Rider findByPhone(String phone) {
        return lambdaQuery().eq(Rider::getPhone, phone).one();
    }

    /** 对骑手行加锁，供指派和工作状态切换事务使用。 */
    @Override
    public Rider getByIdForUpdate(Long riderId) {
        return riderMapper.selectByIdForUpdate(riderId);
    }
}
