package com.medicine.config;

import com.medicine.common.exception.UnauthorizedException;
import com.medicine.interceptor.UserAuthInterceptor;
import com.medicine.pojo.entity.UserAccount;
import com.medicine.service.UserAccountService;
import com.medicine.service.UserTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserAuthInterceptorTest {

    @Mock
    private UserTokenService tokenService;
    @Mock
    private UserAccountService userAccountService;

    private UserAuthInterceptor interceptor;

    @BeforeEach
    void setUp() {
        interceptor = new UserAuthInterceptor(tokenService, userAccountService);
    }

    @Test
    void shouldRejectRequestWithoutValidToken() {
        MockHttpServletRequest request = new MockHttpServletRequest();

        assertThrows(UnauthorizedException.class,
                () -> interceptor.preHandle(request, new MockHttpServletResponse(), new Object()));
    }

    @Test
    void shouldAttachUserIdForValidToken() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer valid-token");
        when(tokenService.resolveUserId("valid-token")).thenReturn(9L);
        when(userAccountService.getById(9L)).thenReturn(UserAccount.builder().id(9L).status(1).build());

        boolean result = interceptor.preHandle(request, new MockHttpServletResponse(), new Object());

        assertTrue(result);
        assertEquals(9L, request.getAttribute(UserAuthInterceptor.USER_ID_ATTRIBUTE));
    }
}
