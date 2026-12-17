package com.hbcit.smartag.controller;

import com.hbcit.smartag.dto.UserLoginDto;
import com.hbcit.smartag.dto.UserQueryDto;
import com.hbcit.smartag.entity.User;
import com.hbcit.smartag.result.PageResult;
import com.hbcit.smartag.result.Result;
import com.hbcit.smartag.service.UserService;
import com.hbcit.smartag.vo.UserLoginVO;
import com.hbcit.smartag.vo.UserVO;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 控制器：只做「接与发」—— 接收请求、返回结果，不写业务逻辑。
 * @RequestBody 将前端 JSON 自动绑定为 DTO 对象
 */
@RestController
@RequestMapping("/api/user")
public class UserController {

    @Autowired
    private UserService userService;

    @PostMapping("/login")
    public Result<UserLoginVO> login(@Valid @RequestBody UserLoginDto dto) {
        return userService.login(dto);
    }

    // ===== 整合新增：对应老师前端 UserManage.vue / FarmingOperationCard.vue =====

    /** 全部用户（农事指派的用户下拉框） */
    @GetMapping("/list")
    public Result<List<UserVO>> list() {
        return userService.listAll();
    }

    /** 条件分页 */
    @PostMapping("/page")
    public Result<PageResult<UserVO>> page(@RequestBody UserQueryDto query) {
        return userService.page(query);
    }

    @PutMapping("/update")
    public Result<Void> update(@RequestBody User user) {
        return userService.update(user);
    }

    /** 新增用户：路径大小写与前端保持一致（前端写的是 /user/Register） */
    @PostMapping("/Register")
    public Result<Void> register(@RequestBody User user) {
        return userService.register(user);
    }

    @DeleteMapping("/delete")
    public Result<Void> delete(@RequestParam String userId) {
        return userService.delete(userId);
    }
}
