package com.medicine.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminLoginDTO {

    @NotBlank(message = "请输入管理员账号")
    @Size(max = 50, message = "管理员账号长度不能超过 50 个字符")
    private String username;

    @NotBlank(message = "请输入密码")
    @Size(max = 100, message = "密码长度不能超过 100 个字符")
    @ToString.Exclude
    private String password;
}
