package com.hbcit.smartag.service;

import com.hbcit.smartag.dto.UserLoginDto;
import com.hbcit.smartag.dto.UserQueryDto;
import com.hbcit.smartag.entity.User;
import com.hbcit.smartag.result.PageResult;
import com.hbcit.smartag.result.Result;
import com.hbcit.smartag.vo.UserLoginVO;
import com.hbcit.smartag.vo.UserVO;

import java.util.List;

/**
 * 业务接口：只做业务判断（对错、组装），不关心数据怎么存取
 */
public interface UserService {

    /**
     * 用户登录：校验账号密码，通过后签发 JWT 令牌
     */
    Result<UserLoginVO> login(UserLoginDto dto);

    // ===== 整合新增：用户管理（对应老师前端 UserManage.vue） =====

    /** 全部用户（农事指派时的下拉框用） */
    Result<List<UserVO>> listAll();

    /** 条件分页查询 */
    Result<PageResult<UserVO>> page(UserQueryDto query);

    /** 修改用户（密码留空表示不改密码） */
    Result<Void> update(User user);

    /** 新增用户（密码用 BCrypt 加密后入库） */
    Result<Void> register(User user);

    /** 删除用户 */
    Result<Void> delete(String userId);
}
