package com.exam.dto;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;

@Data
public class UserDTO {
    private Long id;
    @NotBlank(message = "用户名不能为空")
    private String username;
    private String password;
    private String realName;
    @NotBlank(message = "角色不能为空")
    private String role;
    private String className;
    private Integer status;
    /** 答题次数上限，不传默认 3 */
    private Integer attemptLimit;
}
