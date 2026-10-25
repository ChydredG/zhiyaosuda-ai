package com.medicine.cloud.account.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AdminAccountView {
    private Long id;
    private String name;
    private String username;
    private String phone;
    private String email;
    private String avatarUrl;
    private Integer status;
    private LocalDateTime lastLoginTime;
}
