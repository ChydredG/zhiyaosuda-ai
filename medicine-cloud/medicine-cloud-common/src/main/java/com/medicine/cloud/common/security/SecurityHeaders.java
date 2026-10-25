package com.medicine.cloud.common.security;

public final class SecurityHeaders {
    public static final String USER_ID = "X-User-Id";
    public static final String ADMIN_ID = "X-Admin-Id";
    public static final String RIDER_ID = "X-Rider-Id";
    public static final String SUBJECT_TYPE = "X-Subject-Type";
    public static final String GATEWAY_TOKEN = "X-Gateway-Token";
    public static final String INTERNAL_TOKEN = "X-Internal-Token";
    public static final String REQUEST_ID = "X-Request-Id";

    private SecurityHeaders() {
    }
}
