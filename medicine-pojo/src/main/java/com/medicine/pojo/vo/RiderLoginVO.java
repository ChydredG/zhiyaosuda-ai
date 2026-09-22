package com.medicine.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 骑手登录成功后返回的会话信息。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RiderLoginVO {
    /** 骑手访问令牌。 */
    private String token;
    /** 令牌剩余有效秒数。 */
    private Long expiresIn;
    /** 当前骑手信息。 */
    private RiderVO rider;
}
