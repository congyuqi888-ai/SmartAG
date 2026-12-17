package com.hbcit.smartag.dto;

import lombok.Data;

/** 用户分页查询条件（前端 UserManage.vue 的 query 对象） */
@Data
public class UserQueryDto {

    private String userId;

    private String userName;

    private Integer userLevel;

    private Integer page = 1;

    private Integer pageSize = 10;
}
