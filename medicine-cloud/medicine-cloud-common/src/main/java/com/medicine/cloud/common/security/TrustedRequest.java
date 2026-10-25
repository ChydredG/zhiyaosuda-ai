package com.medicine.cloud.common.security;

import com.medicine.cloud.common.exception.BusinessException;

public final class TrustedRequest {
    private TrustedRequest() {
    }

    public static Long requiredId(String value, String role) {
        if (value == null || value.trim().isEmpty()) {
            throw new BusinessException("UNAUTHORIZED", "缺少" + role + "身份，请通过网关访问");
        }
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException exception) {
            throw new BusinessException("UNAUTHORIZED", role + "身份格式错误");
        }
    }
}
