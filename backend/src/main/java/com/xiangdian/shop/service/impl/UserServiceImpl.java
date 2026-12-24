package com.xiangdian.shop.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiangdian.shop.common.BizException;
import com.xiangdian.shop.common.PasswordUtil;
import com.xiangdian.shop.dto.ExtraRequests;
import com.xiangdian.shop.dto.Requests;
import com.xiangdian.shop.entity.Address;
import com.xiangdian.shop.entity.Cart;
import com.xiangdian.shop.entity.Coupon;
import com.xiangdian.shop.entity.Favorite;
import com.xiangdian.shop.entity.Order;
import com.xiangdian.shop.entity.User;
import com.xiangdian.shop.mapper.AddressMapper;
import com.xiangdian.shop.mapper.CartMapper;
import com.xiangdian.shop.mapper.CouponMapper;
import com.xiangdian.shop.mapper.FavoriteMapper;
import com.xiangdian.shop.mapper.OrderMapper;
import com.xiangdian.shop.mapper.UserMapper;
import com.xiangdian.shop.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class UserServiceImpl implements UserService {

    private static final Set<String> VALID_ROLES = Set.of("CUSTOMER", "MERCHANT", "ADMIN");
    private static final Set<String> VALID_STATUS = Set.of("ACTIVE", "DISABLED");

    private final UserMapper userMapper;
    private final CartMapper cartMapper;
    private final CouponMapper couponMapper;
    private final OrderMapper orderMapper;
    private final FavoriteMapper favoriteMapper;
    private final AddressMapper addressMapper;

    public UserServiceImpl(UserMapper userMapper, CartMapper cartMapper, CouponMapper couponMapper,
                           OrderMapper orderMapper, FavoriteMapper favoriteMapper, AddressMapper addressMapper) {
        this.userMapper = userMapper;
        this.cartMapper = cartMapper;
        this.couponMapper = couponMapper;
        this.orderMapper = orderMapper;
        this.favoriteMapper = favoriteMapper;
        this.addressMapper = addressMapper;
    }

    @Override
    public List<User> listAll() {
        return userMapper.selectList(new LambdaQueryWrapper<User>().orderByAsc(User::getId));
    }

    @Override
    public User getById(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw BizException.notFound("USER_NOT_FOUND", "用户不存在");
        }
        return user;
    }

    @Override
    public Map<String, Object> getProfileSummary(Long userId) {
        User user = getById(userId);
        List<Order> userOrders = orderMapper.selectList(
                new LambdaQueryWrapper<Order>().eq(Order::getUserId, userId)
        );
        Map<String, Long> orderCounts = new LinkedHashMap<>();
        orderCounts.put("PENDING_PAYMENT", userOrders.stream().filter(o -> "PENDING_PAYMENT".equals(o.getStatus())).count());
        orderCounts.put("PAID", userOrders.stream().filter(o -> "PAID".equals(o.getStatus())).count());
        orderCounts.put("SHIPPED", userOrders.stream().filter(o -> "SHIPPED".equals(o.getStatus())).count());
        orderCounts.put("COMPLETED", userOrders.stream().filter(o -> "COMPLETED".equals(o.getStatus())).count());
        orderCounts.put("CANCELLED", userOrders.stream().filter(o -> "CANCELLED".equals(o.getStatus())).count());
        orderCounts.put("REFUNDED", userOrders.stream().filter(o -> "REFUNDED".equals(o.getStatus())).count());
        orderCounts.put("ALL", (long) userOrders.size());

        long availableCoupons = couponMapper.selectCount(
                new LambdaQueryWrapper<Coupon>()
                        .eq(Coupon::getUserId, userId)
                        .eq(Coupon::getStatus, "AVAILABLE")
                        .gt(Coupon::getExpiredAt, LocalDateTime.now())
        );
        long favoriteCount = favoriteMapper.selectCount(
                new LambdaQueryWrapper<Favorite>().eq(Favorite::getUserId, userId)
        );
        long addressCount = addressMapper.selectCount(
                new LambdaQueryWrapper<Address>().eq(Address::getUserId, userId)
        );

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("user", user);
        summary.put("orderCounts", orderCounts);
        summary.put("availableCoupons", availableCoupons);
        summary.put("favoriteCount", favoriteCount);
        summary.put("addressCount", addressCount);
        return summary;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public User create(Requests.UserRequest request) {
        String role = request.getRole() == null || request.getRole().isBlank() ? "CUSTOMER" : request.getRole().trim().toUpperCase();
        if (!VALID_ROLES.contains(role)) {
            throw BizException.badRequest("INVALID_ROLE", "角色仅支持 CUSTOMER/MERCHANT/ADMIN");
        }
        Long dupUsername = userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getUsername, request.getUsername().trim()));
        if (dupUsername > 0) {
            throw BizException.conflict("USERNAME_EXISTS", "用户名已存在");
        }
        Long dupPhone = userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getPhone, request.getPhone().trim()));
        if (dupPhone > 0) {
            throw BizException.conflict("PHONE_EXISTS", "手机号已被注册");
        }
        User user = new User();
        user.setUsername(request.getUsername().trim());
        user.setPasswordHash(PasswordUtil.hash("123456"));
        user.setNickname(request.getNickname().trim());
        user.setPhone(request.getPhone().trim());
        user.setRole(role);
        user.setStatus("ACTIVE");
        user.setAvatar(request.getAvatar() == null || request.getAvatar().isBlank() ? "😺" : request.getAvatar().trim());
        LocalDateTime now = LocalDateTime.now();
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        userMapper.insert(user);

        Cart cart = new Cart();
        cart.setUserId(user.getId());
        cart.setVersion(1);
        cart.setUpdatedAt(now);
        cartMapper.insert(cart);

        return user;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public User update(Long id, Requests.UserRequest request) {
        User existing = getById(id);
        Long dupPhone = userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getPhone, request.getPhone().trim()).ne(User::getId, id)
        );
        if (dupPhone > 0) {
            throw BizException.conflict("PHONE_EXISTS", "手机号已被其他账号使用");
        }
        existing.setNickname(request.getNickname().trim());
        existing.setPhone(request.getPhone().trim());
        if (request.getAvatar() != null && !request.getAvatar().isBlank()) {
            existing.setAvatar(request.getAvatar().trim());
        }
        if (request.getRole() != null && !request.getRole().isBlank()) {
            String role = request.getRole().trim().toUpperCase();
            if (!VALID_ROLES.contains(role)) {
                throw BizException.badRequest("INVALID_ROLE", "角色仅支持 CUSTOMER/MERCHANT/ADMIN");
            }
            existing.setRole(role);
        }
        existing.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(existing);
        return existing;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public User updateSelfProfile(Long userId, ExtraRequests.ProfileUpdateRequest request) {
        User existing = getById(userId);
        Long dupPhone = userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getPhone, request.getPhone().trim()).ne(User::getId, userId)
        );
        if (dupPhone > 0) {
            throw BizException.conflict("PHONE_EXISTS", "手机号已被其他账号使用");
        }
        existing.setNickname(request.getNickname().trim());
        existing.setPhone(request.getPhone().trim());
        if (request.getAvatar() != null && !request.getAvatar().isBlank()) {
            existing.setAvatar(request.getAvatar().trim());
        }
        if (request.getNewPassword() != null && !request.getNewPassword().isBlank()) {
            existing.setPasswordHash(PasswordUtil.hash(request.getNewPassword().trim()));
        }
        existing.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(existing);
        return existing;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public User updateStatus(Long id, String status) {
        User existing = getById(id);
        String normalized = status == null ? "" : status.trim().toUpperCase();
        if (!VALID_STATUS.contains(normalized)) {
            throw BizException.badRequest("INVALID_STATUS", "用户状态仅支持 ACTIVE 或 DISABLED");
        }
        existing.setStatus(normalized);
        existing.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(existing);
        return existing;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        getById(id);
        Long orderCount = orderMapper.selectCount(new LambdaQueryWrapper<Order>().eq(Order::getUserId, id));
        if (orderCount > 0) {
            throw BizException.conflict("USER_HAS_ORDERS", "该用户存在历史订单，请改为禁用状态而非直接删除");
        }
        cartMapper.delete(new LambdaQueryWrapper<Cart>().eq(Cart::getUserId, id));
        couponMapper.delete(new LambdaQueryWrapper<Coupon>().eq(Coupon::getUserId, id));
        addressMapper.delete(new LambdaQueryWrapper<Address>().eq(Address::getUserId, id));
        favoriteMapper.delete(new LambdaQueryWrapper<Favorite>().eq(Favorite::getUserId, id));
        userMapper.deleteById(id);
    }
}
