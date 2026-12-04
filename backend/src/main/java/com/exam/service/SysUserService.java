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
    void deleteUser(Long id);
    List<SysUser> listUsers();
}
