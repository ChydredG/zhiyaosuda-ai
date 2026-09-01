package com.medicine.service;

import com.medicine.pojo.vo.SmsCodeVO;

public interface SmsCodeService {
    SmsCodeVO sendLoginCode(String phone, String clientIp);

    void verifyLoginCode(String phone, String code);
}
