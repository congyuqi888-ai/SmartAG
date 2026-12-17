package com.hbcit.smartag.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 用户实体：与数据库 user 表字段一一对应，负责存取数据库。
 * user_id / user_name / user_password / user_level 通过驼峰映射自动对应
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@TableName("user")
public class User {

    /**
     * 用户ID（登录账号）。
     * 字符串主键由业务侧录入，不是自增，所以用 IdType.INPUT；
     * 必须标注 @TableId，否则 MyBatis-Plus 的 selectById / deleteById 不可用
     */
    @TableId(value = "user_id", type = IdType.INPUT)
    private String userId;

    /** 用户名 */
    private String userName;

    /** 数据库中的密码字段（BCrypt 密文） */
    private String userPassword;

    /** 用户等级：1 = 超级管理员 */
    private Integer userLevel;
}
