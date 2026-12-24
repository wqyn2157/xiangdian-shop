package com.xiangdian.shop.common;

import com.xiangdian.shop.entity.User;
import jakarta.servlet.http.HttpServletRequest;

import java.util.Set;

public final class AuthHelper {

    public static final String ATTR_USER = "AUTH_CURRENT_USER";
    private static final Set<String> MERCHANT_ROLES = Set.of("MERCHANT", "ADMIN");

    private AuthHelper() {
    }

    public static User currentUserOrNull(HttpServletRequest request) {
        Object attr = request.getAttribute(ATTR_USER);
        return attr instanceof User user ? user : null;
    }

    public static User requireLogin(HttpServletRequest request) {
        User user = currentUserOrNull(request);
        if (user == null) {
            throw BizException.unauthorized("UNAUTHORIZED", "请先登录后再执行此操作");
        }
        return user;
    }

    public static Long requireUserId(HttpServletRequest request) {
        return requireLogin(request).getId();
    }

    public static User requireMerchant(HttpServletRequest request) {
        User user = requireLogin(request);
        if (!MERCHANT_ROLES.contains(user.getRole())) {
            throw BizException.forbidden("FORBIDDEN", "当前为普通买家账号，仅商家或管理员可操作");
        }
        return user;
    }
}
