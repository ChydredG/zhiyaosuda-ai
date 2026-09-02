package com.medicine.controller.common;

import com.medicine.common.exception.BusinessException;
import com.medicine.common.exception.UnauthorizedException;
import com.medicine.common.result.Result;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void shouldExposeStableBusinessErrorCode() {
        Result<Void> result = handler.handleBusinessException(
                new BusinessException("DRUG_CATEGORY_PARENT_DISABLED", "父分类已停用"));

        assertEquals(0, result.getCode());
        assertEquals("DRUG_CATEGORY_PARENT_DISABLED", result.getErrorCode());
        assertEquals("父分类已停用", result.getMessage());
    }

    @Test
    void shouldExposeUnauthorizedErrorCode() {
        Result<Void> result = handler.handleUnauthorized(new UnauthorizedException("请先登录"));

        assertEquals("UNAUTHORIZED", result.getErrorCode());
    }
}
