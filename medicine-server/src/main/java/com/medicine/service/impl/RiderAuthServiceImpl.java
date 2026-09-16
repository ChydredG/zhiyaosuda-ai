package com.medicine.service.impl;

import com.medicine.common.exception.BusinessException;
import com.medicine.common.exception.UnauthorizedException;
import com.medicine.pojo.entity.Rider;
import com.medicine.pojo.vo.RiderLoginVO;
import com.medicine.pojo.vo.RiderVO;
import com.medicine.pojo.vo.SmsCodeVO;
import com.medicine.service.RiderAuthService;
import com.medicine.service.RiderService;
import com.medicine.service.RiderTokenService;
import com.medicine.service.SmsCodeService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/** 骑手短信登录业务实现。 */
@Service
public class RiderAuthServiceImpl implements RiderAuthService {
    private final SmsCodeService smsCodeService;
    private final RiderService riderService;
    private final RiderTokenService riderTokenService;

    /** 注入短信、骑手账号和骑手令牌服务。 */
    public RiderAuthServiceImpl(SmsCodeService smsCodeService,
                                RiderService riderService,
                                RiderTokenService riderTokenService) {
        this.smsCodeService = smsCodeService;
        this.riderService = riderService;
        this.riderTokenService = riderTokenService;
    }

    /**
     * 先检查手机号对应的骑手存在且已启用，再调用公共短信服务发送验证码。
     */
    @Override
    public SmsCodeVO sendLoginCode(String phone, String clientIp) {
        Rider rider = riderService.findByPhone(phone);
        if (rider == null) {
            throw new BusinessException("RIDER_NOT_REGISTERED", "该手机号尚未登记为骑手，请联系管理员");
        }
        if (!Integer.valueOf(1).equals(rider.getStatus())) {
            throw new BusinessException("RIDER_DISABLED", "当前骑手账号已被禁用");
        }
        return smsCodeService.sendLoginCode(phone, clientIp);
    }

    /**
     * 校验短信验证码和骑手登记状态，更新最后登录时间并创建独立骑手令牌。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public RiderLoginVO loginBySms(String phone, String code) {
        smsCodeService.verifyLoginCode(phone, code);
        Rider rider = riderService.findByPhone(phone);
        if (rider == null) {
            throw new BusinessException("RIDER_NOT_REGISTERED", "该手机号尚未登记为骑手，请联系管理员");
        }
        if (!Integer.valueOf(1).equals(rider.getStatus())) {
            throw new BusinessException("RIDER_DISABLED", "当前骑手账号已被禁用");
        }
        rider.setLastLoginTime(LocalDateTime.now());
        if (rider.getWorkStatus() == null || "OFFLINE".equals(rider.getWorkStatus())) {
            rider.setWorkStatus("AVAILABLE");
        }
        riderService.updateById(rider);
        return RiderLoginVO.builder()
                .token(riderTokenService.createToken(rider.getId()))
                .expiresIn(riderTokenService.getExpiresInSeconds())
                .rider(toVo(rider))
                .build();
    }

    /**
     * 根据拦截器解析出的骑手 ID 查询本人资料，并再次确认账号仍处于启用状态。
     */
    @Override
    public RiderVO getCurrentRider(Long riderId) {
        Rider rider = riderService.getById(riderId);
        if (rider == null || !Integer.valueOf(1).equals(rider.getStatus())) {
            throw new UnauthorizedException("骑手登录状态已失效，请重新登录");
        }
        return toVo(rider);
    }

    /** 将数据库实体转换为不包含内部字段的骑手视图。 */
    private RiderVO toVo(Rider rider) {
        RiderVO vo = new RiderVO();
        BeanUtils.copyProperties(rider, vo);
        return vo;
    }
}
