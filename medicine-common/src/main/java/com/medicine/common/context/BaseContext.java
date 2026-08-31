package com.medicine.common.context;

/**
 * 保存当前请求的登录主体 ID。JWT 拦截器接入后负责设置和清理。
 */
public final class BaseContext {

    private static final ThreadLocal<Long> CURRENT_ID = new ThreadLocal<Long>();

    private BaseContext() {
    }

    public static void setCurrentId(Long id) {
        CURRENT_ID.set(id);
    }

    public static Long getCurrentId() {
        return CURRENT_ID.get();
    }

    public static void removeCurrentId() {
        CURRENT_ID.remove();
    }
}
