package com.medicine.service;

public interface AdminTokenService {
    String createToken(Long adminId);

    Long resolveAdminId(String token);

    void revokeToken(String token);

    long getExpiresInSeconds();
}
