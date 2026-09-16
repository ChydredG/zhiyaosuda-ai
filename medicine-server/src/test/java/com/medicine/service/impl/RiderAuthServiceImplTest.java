package com.medicine.service.impl;

import com.medicine.common.exception.BusinessException;
import com.medicine.pojo.entity.Rider;
import com.medicine.pojo.vo.RiderLoginVO;
import com.medicine.service.RiderService;
import com.medicine.service.RiderTokenService;
import com.medicine.service.SmsCodeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 验证骑手登录只允许已登记且启用的骑手。 */
@ExtendWith(MockitoExtension.class)
class RiderAuthServiceImplTest {
    @Mock
    private SmsCodeService smsCodeService;
    @Mock
    private RiderService riderService;
    @Mock
    private RiderTokenService riderTokenService;
    private RiderAuthServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new RiderAuthServiceImpl(smsCodeService, riderService, riderTokenService);
    }

    @Test
    void shouldLoginRegisteredRider() {
        Rider rider = Rider.builder().id(8L).name("张师傅").phone("13800138000")
                .status(1).workStatus("OFFLINE").build();
        when(riderService.findByPhone("13800138000")).thenReturn(rider);
        when(riderTokenService.createToken(8L)).thenReturn("token-8");
        when(riderTokenService.getExpiresInSeconds()).thenReturn(3600L);

        RiderLoginVO result = service.loginBySms("13800138000", "123456");

        verify(smsCodeService).verifyLoginCode("13800138000", "123456");
        verify(riderService).updateById(rider);
        assertEquals("AVAILABLE", rider.getWorkStatus());
        assertEquals("token-8", result.getToken());
        assertEquals("张师傅", result.getRider().getName());
    }

    @Test
    void shouldRejectUnregisteredPhone() {
        when(riderService.findByPhone("13800138000")).thenReturn(null);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.loginBySms("13800138000", "123456"));

        assertEquals("RIDER_NOT_REGISTERED", exception.getCode());
    }
}
