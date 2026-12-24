package com.xiangdian.shop.config;

import com.xiangdian.shop.common.AuthHelper;
import com.xiangdian.shop.common.BizException;
import com.xiangdian.shop.common.TokenService;
import com.xiangdian.shop.entity.User;
import com.xiangdian.shop.mapper.UserMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final TokenService tokenService;
    private final UserMapper userMapper;

    public AuthInterceptor(TokenService tokenService, UserMapper userMapper) {
        this.tokenService = tokenService;
        this.userMapper = userMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String header = request.getHeader("Authorization");
        if (header == null || header.isBlank()) {
            return true;
        }
        if (!header.startsWith("Bearer ")) {
            throw BizException.unauthorized("INVALID_AUTH_HEADER", "认证头格式应为 Bearer <token>");
        }
        String token = header.substring(7).trim();
        if (token.isEmpty()) {
            throw BizException.unauthorized("INVALID_TOKEN", "登录凭证不能为空");
        }
        TokenService.TokenClaims claims = tokenService.verify(token);
        User user = userMapper.selectById(claims.userId());
        if (user == null) {
            throw BizException.unauthorized("USER_NOT_FOUND", "账号不存在，请重新登录");
        }
        if (!"ACTIVE".equals(user.getStatus())) {
            throw BizException.forbidden("USER_DISABLED", "该账号已被禁用，请联系管理员");
        }
        request.setAttribute(AuthHelper.ATTR_USER, user);
        return true;
    }
}
