package com.exam.security;

import com.exam.common.BusinessException;
import com.exam.common.ResultCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;

/**
 * 角色鉴权拦截器：检查 @RequireRole 注解，越权返回 403
 */
@Slf4j
@Component
public class PermissionInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod method)) {
            return true;
        }
        RequireRole annotation = method.getMethodAnnotation(RequireRole.class);
        if (annotation == null) {
            annotation = method.getBeanType().getAnnotation(RequireRole.class);
        }
        if (annotation == null) {
            return true;
        }
        UserContext.LoginUser user = UserContext.get();
        if (user == null || user.getRole() == null) {
            throw BusinessException.of(ResultCode.UNAUTHORIZED);
        }
        String role = user.getRole();
        if (!Arrays.asList(annotation.value()).contains(role) && !"ADMIN".equals(role)) {
            log.warn("越权访问: user={}, role={}, path={}", user.getUsername(), role, request.getRequestURI());
            throw BusinessException.of(ResultCode.FORBIDDEN);
        }
        return true;
    }
}
