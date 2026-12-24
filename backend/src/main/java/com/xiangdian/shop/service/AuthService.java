package com.xiangdian.shop.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiangdian.shop.common.BizException;
import com.xiangdian.shop.common.PasswordUtil;
import com.xiangdian.shop.common.TokenService;
import com.xiangdian.shop.dto.ExtraRequests;
import com.xiangdian.shop.entity.Cart;
import com.xiangdian.shop.entity.User;
import com.xiangdian.shop.mapper.CartMapper;
import com.xiangdian.shop.mapper.UserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class AuthService {

    private final UserMapper userMapper;
    private final CartMapper cartMapper;
    private final TokenService tokenService;

    public AuthService(UserMapper userMapper, CartMapper cartMapper, TokenService tokenService) {
        this.userMapper = userMapper;
        this.cartMapper = cartMapper;
        this.tokenService = tokenService;
    }

    public Map<String, Object> login(ExtraRequests.LoginRequest req) {
        String account = req.getAccount().trim();
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>()
                        .eq(User::getUsername, account)
                        .or()
                        .eq(User::getPhone, account)
        );
        if (user == null || !PasswordUtil.matches(req.getPassword(), user.getPasswordHash())) {
            throw BizException.unauthorized("INVALID_CREDENTIALS", "账号或密码错误");
        }
        if (!"ACTIVE".equals(user.getStatus())) {
            throw BizException.forbidden("USER_DISABLED", "该账号已被禁用，无法登录");
        }
        return buildAuthPayload(user);
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> register(ExtraRequests.RegisterRequest req) {
        String username = req.getUsername().trim();
        String phone = req.getPhone().trim();
        if (userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getUsername, username)) > 0) {
            throw BizException.conflict("USERNAME_EXISTS", "用户名已存在");
        }
        if (userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getPhone, phone)) > 0) {
            throw BizException.conflict("PHONE_EXISTS", "手机号已被注册");
        }
        LocalDateTime now = LocalDateTime.now();
        User user = new User();
        user.setUsername(username);
        user.setPasswordHash(PasswordUtil.hash(req.getPassword()));
        user.setNickname(req.getNickname().trim());
        user.setPhone(phone);
        user.setRole("CUSTOMER");
        user.setStatus("ACTIVE");
        user.setAvatar(req.getAvatar() == null || req.getAvatar().isBlank() ? "😺" : req.getAvatar().trim());
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        userMapper.insert(user);

        Cart cart = new Cart();
        cart.setUserId(user.getId());
        cart.setVersion(1);
        cart.setUpdatedAt(now);
        cartMapper.insert(cart);

        return buildAuthPayload(user);
    }

    private Map<String, Object> buildAuthPayload(User user) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("token", tokenService.createToken(user.getId(), user.getRole()));
        map.put("user", user);
        return map;
    }
}
