package com.medicine.interceptor;

import com.medicine.common.exception.UnauthorizedException;
import com.medicine.common.properties.InternalTokenProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiInternalAuthInterceptorTest {

    private AiInternalAuthInterceptor interceptor;

    @BeforeEach
    void setUp() {
        InternalTokenProperties properties = new InternalTokenProperties();
        properties.setServiceToken("test-internal-token");
        interceptor = new AiInternalAuthInterceptor(properties);
    }

    @Test
    void shouldRejectMissingToken() {
        UnauthorizedException exception = assertThrows(
                UnauthorizedException.class,
                () -> interceptor.preHandle(
                        new MockHttpServletRequest(),
                        new MockHttpServletResponse(),
                        new Object()));

        assertEquals("AI_INTERNAL_UNAUTHORIZED", exception.getCode());
    }

    @Test
    void shouldRejectWrongToken() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Internal-Token", "wrong-token");

        assertThrows(
                UnauthorizedException.class,
                () -> interceptor.preHandle(
                        request,
                        new MockHttpServletResponse(),
                        new Object()));
    }

    @Test
    void shouldAllowCorrectToken() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Internal-Token", "test-internal-token");

        boolean allowed = interceptor.preHandle(
                request,
                new MockHttpServletResponse(),
                new Object());

        assertTrue(allowed);
    }
}
