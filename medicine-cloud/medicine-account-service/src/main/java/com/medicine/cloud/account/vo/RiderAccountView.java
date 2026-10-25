package com.medicine.cloud.account.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class RiderAccountView {
    private Long id;
    private String name;
    private String phone;
    private String avatarUrl;
    private Integer status;
    private LocalDateTime lastLoginTime;
}
