package com.exam.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.exam.common.BusinessException;
import com.exam.common.ResultCode;
import com.exam.dto.LoginDTO;
import com.exam.dto.UserDTO;
import com.exam.entity.SysUser;
import com.exam.mapper.SysUserMapper;
import com.exam.security.JwtUtil;
import com.exam.security.UserContext;
import com.exam.service.SysUserService;
import com.exam.vo.LoginVO;
import lombok.RequiredArgsConstructor;
import cn.hutool.crypto.digest.BCrypt;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SysUserServiceImpl extends ServiceImpl<SysUserMapper, SysUser> implements SysUserService {

    private final JwtUtil jwtUtil;
    private final BCrypt encoder = new BCrypt();

    @Override
    public LoginVO login(LoginDTO dto) {
        SysUser user = this.getOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, dto.getUsername()));
        if (user == null) {
            throw BusinessException.of(ResultCode.USER_NOT_FOUND);
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw BusinessException.of(ResultCode.ACCOUNT_DISABLED);
        }
        // 兼容明文初始密码与 BCrypt
        boolean ok = user.getPassword().startsWith("$2")
                ? BCrypt.checkpw(dto.getPassword(), user.getPassword())
                : user.getPassword().equals(dto.getPassword());
        if (!ok) {
            throw BusinessException.of(ResultCode.PASSWORD_ERROR);
        }
        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());
        LoginVO vo = new LoginVO();
        vo.setToken(token);
        vo.setUserId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setRole(user.getRole());
        return vo;
    }

    @Override
    public Long register(UserDTO dto) {
        // 公共注册接口只能注册学生，防止越权注册管理员/教师
        return doCreate(dto, "STUDENT");
    }

    @Override
    public void createUser(UserDTO dto) {
        UserContext.LoginUser current = UserContext.get();
        if (current == null) throw BusinessException.of(ResultCode.UNAUTHORIZED);
        String targetRole = dto.getRole() == null || dto.getRole().isBlank()
                ? "STUDENT" : dto.getRole().toUpperCase();
        if ("ADMIN".equals(targetRole)) {
            throw BusinessException.of(ResultCode.FORBIDDEN, "不可创建管理员账号");
        }
        // 教师只能添加学生
        if ("TEACHER".equals(current.getRole()) && !"STUDENT".equals(targetRole)) {
            throw BusinessException.of(ResultCode.FORBIDDEN, "教师只能添加学生");
        }
        doCreate(dto, targetRole);
    }

    private Long doCreate(UserDTO dto, String role) {
        if (this.getOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, dto.getUsername())) != null) {
            throw BusinessException.of(ResultCode.CONFLICT, "用户名已存在");
        }
        if (dto.getPassword() == null || dto.getPassword().isBlank()) {
            throw BusinessException.of(ResultCode.BAD_REQUEST, "密码不能为空");
        }
        SysUser user = new SysUser();
        user.setUsername(dto.getUsername());
        user.setPassword(BCrypt.hashpw(dto.getPassword(), BCrypt.gensalt()));
        user.setRealName(dto.getRealName());
        user.setRole(role);
        user.setClassName(dto.getClassName());
        user.setStatus(1);
        user.setAttemptLimit(normalizeAttemptLimit(dto.getAttemptLimit()));
        this.save(user);
        return user.getId();
    }

    @Override
    public void updateUser(UserDTO dto) {
        if (dto.getId() == null) throw BusinessException.of(ResultCode.BAD_REQUEST, "用户ID不能为空");
        SysUser user = this.getById(dto.getId());
        if (user == null) throw BusinessException.of(ResultCode.USER_NOT_FOUND);
        UserContext.LoginUser current = UserContext.get();
        if (current == null) throw BusinessException.of(ResultCode.UNAUTHORIZED);

        if ("TEACHER".equals(current.getRole())) {
            // 教师只能管理学生，且不能修改角色
            if (!"STUDENT".equals(user.getRole())) {
                throw BusinessException.of(ResultCode.FORBIDDEN, "教师只能管理学生");
            }
            if (dto.getRole() != null && !"STUDENT".equals(dto.getRole().toUpperCase())) {
                throw BusinessException.of(ResultCode.FORBIDDEN, "教师不能修改用户角色");
            }
            if (dto.getRealName() != null) user.setRealName(dto.getRealName());
            if (dto.getClassName() != null) user.setClassName(dto.getClassName());
            if (dto.getAttemptLimit() != null) user.setAttemptLimit(normalizeAttemptLimit(dto.getAttemptLimit()));
            if (dto.getPassword() != null && !dto.getPassword().isBlank()) {
                user.setPassword(BCrypt.hashpw(dto.getPassword(), BCrypt.gensalt()));
            }
        } else {
            if (dto.getRealName() != null) user.setRealName(dto.getRealName());
            if (dto.getRole() != null && !dto.getRole().isBlank()) {
                String role = dto.getRole().toUpperCase();
                if ("ADMIN".equals(role)) {
                    throw BusinessException.of(ResultCode.FORBIDDEN, "不可将用户设为管理员");
                }
                user.setRole(role);
            }
            if (dto.getClassName() != null) user.setClassName(dto.getClassName());
            if (dto.getStatus() != null) user.setStatus(dto.getStatus());
            if (dto.getAttemptLimit() != null) user.setAttemptLimit(normalizeAttemptLimit(dto.getAttemptLimit()));
            if (dto.getPassword() != null && !dto.getPassword().isBlank()) {
                user.setPassword(BCrypt.hashpw(dto.getPassword(), BCrypt.gensalt()));
            }
        }
        this.updateById(user);
    }

    @Override
    public void updateAttemptLimit(Long userId, Integer attemptLimit) {
        SysUser user = this.getById(userId);
        if (user == null) throw BusinessException.of(ResultCode.USER_NOT_FOUND);
        UserContext.LoginUser current = UserContext.get();
        if (current == null) throw BusinessException.of(ResultCode.UNAUTHORIZED);
        if ("TEACHER".equals(current.getRole()) && !"STUDENT".equals(user.getRole())) {
            throw BusinessException.of(ResultCode.FORBIDDEN, "教师只能调整学生的答题次数");
        }
        user.setAttemptLimit(normalizeAttemptLimit(attemptLimit));
        this.updateById(user);
    }

    private int normalizeAttemptLimit(Integer value) {
        if (value == null || value <= 0) return 3;
        return Math.min(value, 100);
    }

    @Override
    public void deleteUser(Long id) {
        this.removeById(id);
    }

    @Override
    public List<SysUser> listUsers() {
        List<SysUser> users = this.list(new LambdaQueryWrapper<SysUser>().eq(SysUser::getDeleted, 0));
        // 不向前端返回密码哈希
        users.forEach(u -> u.setPassword(null));
        return users;
    }
}
