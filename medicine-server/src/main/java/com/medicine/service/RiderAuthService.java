package com.medicine.service;

import com.medicine.pojo.vo.RiderLoginVO;
import com.medicine.pojo.vo.RiderVO;
import com.medicine.pojo.vo.SmsCodeVO;

/** 骑手认证业务接口。 */
public interface RiderAuthService {
    /** 确认手机号属于启用骑手后发送登录验证码。 */
    SmsCodeVO sendLoginCode(String phone, String clientIp);
    /** 验证短信验证码并为已登记骑手创建登录会话。 */
    RiderLoginVO loginBySms(String phone, String code);
    /** 查询当前登录骑手公开信息。 */
    RiderVO getCurrentRider(Long riderId);
}
