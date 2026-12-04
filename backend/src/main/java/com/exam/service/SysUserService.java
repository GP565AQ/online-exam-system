package com.exam.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.exam.dto.LoginDTO;
import com.exam.dto.UserDTO;
import com.exam.entity.SysUser;
import com.exam.vo.LoginVO;

import java.util.List;

public interface SysUserService extends IService<SysUser> {
    LoginVO login(LoginDTO dto);
    Long register(UserDTO dto);
    void createUser(UserDTO dto);
    void updateUser(UserDTO dto);
    /** 调整用户答题次数（管理员/教师） */
    void updateAttemptLimit(Long userId, Integer attemptLimit);
    void deleteUser(Long id);
    List<SysUser> listUsers();
}
