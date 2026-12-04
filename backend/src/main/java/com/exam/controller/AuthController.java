package com.exam.controller;

import com.exam.common.Result;
import com.exam.dto.LoginDTO;
import com.exam.dto.UserDTO;
import com.exam.security.RequireRole;
import com.exam.service.SysUserService;
import com.exam.vo.LoginVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "认证与用户")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final SysUserService userService;

    @Operation(summary = "登录")
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginDTO dto) {
        return Result.ok(userService.login(dto));
    }

    @Operation(summary = "注册")
    @PostMapping("/register")
    public Result<Long> register(@Valid @RequestBody UserDTO dto) {
        return Result.ok(userService.register(dto));
    }

    @Operation(summary = "用户列表")
    @GetMapping("/users")
    @RequireRole({"ADMIN", "TEACHER"})
    public Result<List<?>> users() {
        return Result.ok(userService.listUsers());
    }

    @Operation(summary = "新增用户（管理员可加老师/学生，老师只能加学生）")
    @PostMapping("/users")
    @RequireRole({"ADMIN", "TEACHER"})
    public Result<Void> createUser(@Valid @RequestBody UserDTO dto) {
        userService.createUser(dto);
        return Result.ok();
    }

    @Operation(summary = "更新用户")
    @PutMapping("/users")
    @RequireRole({"ADMIN", "TEACHER"})
    public Result<Void> updateUser(@RequestBody UserDTO dto) {
        userService.updateUser(dto);
        return Result.ok();
    }

    @Operation(summary = "调整用户答题次数（管理员/老师）")
    @PutMapping("/users/{id}/attempt-limit")
    @RequireRole({"ADMIN", "TEACHER"})
    public Result<Void> updateAttemptLimit(@PathVariable Long id, @RequestParam Integer limit) {
        userService.updateAttemptLimit(id, limit);
        return Result.ok();
    }
}
