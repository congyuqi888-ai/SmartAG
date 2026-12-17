package com.hbcit.smartag.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 登录请求对象：只接收前端传来的字段，避免前端传多余参数
 */
@Data
public class UserLoginDto {

    /** 用户ID（登录账号），不能为空 */
    @NotBlank(message = "用户ID不能为空")
    private String userId;

    /** 登录密码，不能为空 */
    @NotBlank(message = "登录密码不能为空")
    private String password;
}
