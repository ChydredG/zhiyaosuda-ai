package com.medicine.service;

public interface UserTokenService {
    String createToken(Long userId);

    Long resolveUserId(String token);

    void revokeToken(String token);

    long getExpiresInSeconds();
}
