package com.medicine.config;

import com.medicine.common.exception.UnauthorizedException;
import com.medicine.interceptor.AdminAuthInterceptor;
import com.medicine.pojo.entity.AdminUser;
import com.medicine.service.AdminTokenService;
import com.medicine.service.AdminUserService;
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
class AdminAuthInterceptorTest {

    @Mock
    private AdminTokenService tokenService;
    @Mock
    private AdminUserService adminUserService;

    private AdminAuthInterceptor interceptor;

    @BeforeEach
    void setUp() {
        interceptor = new AdminAuthInterceptor(tokenService, adminUserService);
    }

    @Test
    void shouldRejectRequestWithoutValidToken() {
        MockHttpServletRequest request = new MockHttpServletRequest();

        assertThrows(UnauthorizedException.class,
                () -> interceptor.preHandle(request, new MockHttpServletResponse(), new Object()));
    }

    @Test
    void shouldAttachAdminIdForValidToken() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer valid-token");
        when(tokenService.resolveAdminId("valid-token")).thenReturn(1L);
        when(adminUserService.getById(1L)).thenReturn(AdminUser.builder().id(1L).status(1).build());

        boolean result = interceptor.preHandle(request, new MockHttpServletResponse(), new Object());

        assertTrue(result);
        assertEquals(1L, request.getAttribute(AdminAuthInterceptor.ADMIN_ID_ATTRIBUTE));
    }
}
