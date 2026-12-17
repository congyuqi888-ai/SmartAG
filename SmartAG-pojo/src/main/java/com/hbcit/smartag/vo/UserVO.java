package com.hbcit.smartag.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 用户列表 / 分页返回对象：剔除密码字段 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserVO {

    private String userId;

    private String userName;

    private Integer userLevel;
}
