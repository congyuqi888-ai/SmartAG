package com.hbcit.smartag.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hbcit.smartag.dto.UserLoginDto;
import com.hbcit.smartag.dto.UserQueryDto;
import com.hbcit.smartag.entity.User;
import com.hbcit.smartag.exception.BusinessException;
import com.hbcit.smartag.mapper.UserMapper;
import com.hbcit.smartag.result.PageResult;
import com.hbcit.smartag.result.Result;
import com.hbcit.smartag.service.UserService;
import com.hbcit.smartag.util.BCryptUtil;
import com.hbcit.smartag.util.JwtUtil;
import com.hbcit.smartag.vo.UserLoginVO;
import com.hbcit.smartag.vo.UserVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * 登录业务实现：只按用户ID查库，再用 BCrypt 正向比对密码，
 * 校验通过后签发 JWT 令牌并组装 VO 返回
 */
@Service
public class UserServiceImpl implements UserService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private JwtUtil jwtUtil;

    @Override
    public Result<UserLoginVO> login(UserLoginDto dto) {
        // 只按用户名查，不再用密码查库（密码在库中是 BCrypt 密文，每次加盐结果都不同）
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUserId, dto.getUserId()));

        // 用户不存在与密码错误返回同一提示，避免暴露账号是否存在
        if (user == null || !BCryptUtil.matches(dto.getPassword(), user.getUserPassword())) {
            throw new BusinessException("登录失败，用户名或密码错误");
        }

        // 通过校验后签发令牌
        String token = jwtUtil.generateToken(user.getUserId(), user.getUserName(), user.getUserLevel());

        UserLoginVO vo = UserLoginVO.builder()
                .userId(user.getUserId())
                .userName(user.getUserName())
                .userLevel(user.getUserLevel())
                .token(token)
                .build();

        return Result.success(vo);
    }

    // ===================== 整合新增：用户管理 =====================

    @Override
    public Result<List<UserVO>> listAll() {
        List<User> users = userMapper.selectList(
                new LambdaQueryWrapper<User>().orderByAsc(User::getUserLevel));
        List<UserVO> voList = new ArrayList<>();
        for (User u : users) {
            voList.add(UserVO.builder()
                    .userId(u.getUserId())
                    .userName(u.getUserName())
                    .userLevel(u.getUserLevel())
                    .build());
        }
        return Result.success(voList);
    }

    @Override
    public Result<PageResult<UserVO>> page(UserQueryDto query) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getUserId())) {
            wrapper.like(User::getUserId, query.getUserId());
        }
        if (StringUtils.hasText(query.getUserName())) {
            wrapper.like(User::getUserName, query.getUserName());
        }
        if (query.getUserLevel() != null) {
            wrapper.eq(User::getUserLevel, query.getUserLevel());
        }
        long total = userMapper.selectCount(wrapper);

        int p = (query.getPage() == null || query.getPage() <= 0) ? 1 : query.getPage();
        int s = (query.getPageSize() == null || query.getPageSize() <= 0) ? 10 : query.getPageSize();
        wrapper.orderByAsc(User::getUserLevel).last("LIMIT " + (p - 1) * s + "," + s);

        List<User> users = userMapper.selectList(wrapper);
        List<UserVO> voList = new ArrayList<>();
        for (User u : users) {
            voList.add(UserVO.builder()
                    .userId(u.getUserId())
                    .userName(u.getUserName())
                    .userLevel(u.getUserLevel())
                    .build());
        }
        return Result.success(PageResult.of(voList, total));
    }

    @Override
    public Result<Void> update(User user) {
        if (!StringUtils.hasText(user.getUserId())) {
            throw new BusinessException("用户ID不能为空");
        }
        User exist = userMapper.selectById(user.getUserId());
        if (exist == null) {
            throw new BusinessException("用户不存在");
        }
        exist.setUserName(user.getUserName());
        if (user.getUserLevel() != null) {
            exist.setUserLevel(user.getUserLevel());
        }
        // 前端编辑时密码框是空的，表示「不修改密码」
        if (StringUtils.hasText(user.getUserPassword())) {
            exist.setUserPassword(BCryptUtil.encode(user.getUserPassword()));
        }
        userMapper.updateById(exist);
        return Result.success(null);
    }

    @Override
    public Result<Void> register(User user) {
        if (!StringUtils.hasText(user.getUserId()) || !StringUtils.hasText(user.getUserPassword())) {
            throw new BusinessException("用户ID和密码不能为空");
        }
        if (userMapper.selectById(user.getUserId()) != null) {
            throw new BusinessException("该用户ID已存在");
        }
        user.setUserLevel(user.getUserLevel() == null ? 3 : user.getUserLevel());
        user.setUserPassword(BCryptUtil.encode(user.getUserPassword()));
        userMapper.insert(user);
        return Result.success(null);
    }

    @Override
    public Result<Void> delete(String userId) {
        if (!StringUtils.hasText(userId)) {
            throw new BusinessException("用户ID不能为空");
        }
        userMapper.deleteById(userId);
        return Result.success(null);
    }
}
