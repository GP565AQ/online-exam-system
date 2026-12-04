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
        if (this.getOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, dto.getUsername())) != null) {
            throw BusinessException.of(ResultCode.CONFLICT, "用户名已存在");
        }
        SysUser user = new SysUser();
        user.setUsername(dto.getUsername());
        user.setPassword(BCrypt.hashpw(dto.getPassword(), BCrypt.gensalt()));
        user.setRealName(dto.getRealName());
        user.setRole(dto.getRole() == null ? "STUDENT" : dto.getRole());
        user.setClassName(dto.getClassName());
        user.setStatus(1);
        this.save(user);
        return user.getId();
    }

    @Override
    public void createUser(UserDTO dto) {
        register(dto);
    }

    @Override
    public void updateUser(UserDTO dto) {
        SysUser user = this.getById(dto.getId());
        if (user == null) throw BusinessException.of(ResultCode.USER_NOT_FOUND);
        user.setRealName(dto.getRealName());
        user.setRole(dto.getRole());
        user.setClassName(dto.getClassName());
        user.setStatus(dto.getStatus());
        if (dto.getPassword() != null && !dto.getPassword().isBlank()) {
            user.setPassword(BCrypt.hashpw(dto.getPassword(), BCrypt.gensalt()));
        }
        this.updateById(user);
    }

    @Override
    public void deleteUser(Long id) {
        this.removeById(id);
    }

    @Override
    public List<SysUser> listUsers() {
        return this.list(new LambdaQueryWrapper<SysUser>().eq(SysUser::getDeleted, 0));
    }
}
