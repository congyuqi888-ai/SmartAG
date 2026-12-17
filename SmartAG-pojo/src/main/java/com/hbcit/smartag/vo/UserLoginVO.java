package com.hbcit.smartag.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 登录响应对象：返回给前端的数据，剔除密码等敏感字段，新增 token 令牌
 */
@Data
@Builder
public class UserLoginVO {

    /** 用户ID */
    private String userId;

    /** 用户名 */
    private String userName;

    /** 用户等级：1 = 超级管理员 */
    private int userLevel;

    /** JWT 令牌（三段式：头部.载荷.签名） */
    private String token;
}
