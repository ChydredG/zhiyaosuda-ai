package com.medicine.service.impl;

import com.medicine.common.exception.BusinessException;
import com.medicine.pojo.entity.UserAccount;
import com.medicine.pojo.vo.UserLoginVO;
import com.medicine.service.SmsCodeService;
import com.medicine.service.UserAccountService;
import com.medicine.service.UserTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserAuthServiceImplTest {

    @Mock
    private SmsCodeService smsCodeService;
    @Mock
    private UserAccountService userAccountService;
    @Mock
    private UserTokenService userTokenService;

    private UserAuthServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new UserAuthServiceImpl(smsCodeService, userAccountService, userTokenService);
    }

    @Test
    void shouldLoginExistingUser() {
        UserAccount user = UserAccount.builder()
                .id(9L).phone("13800000000").nickname("测试用户").status(1).build();
        when(userAccountService.findByPhone("13800000000")).thenReturn(user);
        when(userAccountService.updateById(any(UserAccount.class))).thenReturn(true);
        when(userTokenService.createToken(9L)).thenReturn("user-token");
        when(userTokenService.getExpiresInSeconds()).thenReturn(604800L);

        UserLoginVO result = service.loginBySms("13800000000", "123456");

        verify(smsCodeService).verifyLoginCode("13800000000", "123456");
        assertEquals("user-token", result.getToken());
        assertEquals("13800000000", result.getUser().getPhone());
    }

    @Test
    void shouldCreateUserOnFirstLogin() {
        when(userAccountService.findByPhone("13900000000")).thenReturn(null);
        doAnswer(invocation -> {
            UserAccount user = invocation.getArgument(0);
            user.setId(10L);
            return true;
        }).when(userAccountService).save(any(UserAccount.class));
        when(userAccountService.updateById(any(UserAccount.class))).thenReturn(true);
        when(userTokenService.createToken(10L)).thenReturn("new-user-token");

        UserLoginVO result = service.loginBySms("13900000000", "654321");

        assertEquals(10L, result.getUser().getId());
        assertEquals("手机用户0000", result.getUser().getNickname());
    }

    @Test
    void shouldRejectDisabledUser() {
        UserAccount user = UserAccount.builder().id(9L).phone("13800000000").status(0).build();
        when(userAccountService.findByPhone("13800000000")).thenReturn(user);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.loginBySms("13800000000", "123456"));

        assertEquals("USER_DISABLED", exception.getCode());
    }
}
