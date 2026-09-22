package com.medicine.service;

/** 管理骑手独立登录令牌，避免与用户端、管理端令牌混用。 */
public interface RiderTokenService {
    /** 创建并保存骑手令牌。 */
    String createToken(Long riderId);
    /** 解析令牌对应的骑手 ID。 */
    Long resolveRiderId(String token);
    /** 注销令牌。 */
    void revokeToken(String token);
    /** 返回令牌有效期秒数。 */
    long getExpiresInSeconds();
}
