package com.exam.security;

import com.exam.common.BusinessException;
import com.exam.common.ResultCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * JWT 认证拦截器：解析令牌并写入当前用户上下文
 */
@Component
@RequiredArgsConstructor
public class JwtInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String auth = request.getHeader("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) {
            throw BusinessException.of(ResultCode.UNAUTHORIZED);
        }
        String token = auth.substring(7);
        if (!jwtUtil.validateToken(token)) {
            throw BusinessException.of(ResultCode.UNAUTHORIZED, "登录已过期，请重新登录");
        }
        UserContext.LoginUser user = new UserContext.LoginUser();
        user.setUserId(jwtUtil.getUserId(token));
        user.setUsername(jwtUtil.parseToken(token).getSubject());
        user.setRole(jwtUtil.getRole(token));
        UserContext.set(user);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }
}
