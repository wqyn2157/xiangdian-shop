package com.xiangdian.shop.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.xiangdian.shop.common.BizException;
import com.xiangdian.shop.common.PasswordUtil;
import com.xiangdian.shop.dto.Requests;
import com.xiangdian.shop.entity.Cart;
import com.xiangdian.shop.entity.User;
import com.xiangdian.shop.mapper.AddressMapper;
import com.xiangdian.shop.mapper.CartMapper;
import com.xiangdian.shop.mapper.CouponMapper;
import com.xiangdian.shop.mapper.FavoriteMapper;
import com.xiangdian.shop.mapper.OrderMapper;
import com.xiangdian.shop.mapper.UserMapper;
import com.xiangdian.shop.service.impl.UserServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("用户与权限核心业务单元测试 (UserServiceImpl)")
class UserServiceImplTest {

    @Mock private UserMapper userMapper;
    @Mock private CartMapper cartMapper;
    @Mock private CouponMapper couponMapper;
    @Mock private OrderMapper orderMapper;
    @Mock private FavoriteMapper favoriteMapper;
    @Mock private AddressMapper addressMapper;

    @InjectMocks
    private UserServiceImpl userService;

    @Test
    @DisplayName("创建用户：密码加密存储并自动初始化专属购物车")
    void create_validUser_shouldHashPasswordAndInitCart() {
        when(userMapper.selectCount(any(Wrapper.class))).thenReturn(0L, 0L);
        doAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(88L);
            return 1;
        }).when(userMapper).insert(any(User.class));

        Requests.UserRequest req = new Requests.UserRequest();
        req.setUsername("new_buyer");
        req.setNickname("新晋好物家");
        req.setPhone("13912345678");
        req.setRole("CUSTOMER");

        User created = userService.create(req);

        assertEquals(88L, created.getId());
        assertEquals("ACTIVE", created.getStatus());
        assertTrue(PasswordUtil.matches("123456", created.getPasswordHash()));
        verify(cartMapper).insert(any(Cart.class));
    }

    @Test
    @DisplayName("创建用户：用户名已存在时拦截并抛出 USERNAME_EXISTS")
    void create_duplicateUsername_shouldThrowConflict() {
        when(userMapper.selectCount(any(Wrapper.class))).thenReturn(1L);

        Requests.UserRequest req = new Requests.UserRequest();
        req.setUsername("shiguang_demo");
        req.setNickname("重复用户");
        req.setPhone("13912345678");

        BizException ex = assertThrows(BizException.class, () -> userService.create(req));
        assertEquals("USERNAME_EXISTS", ex.getErrorCode());
        verify(userMapper, never()).insert(any(User.class));
    }

    @Test
    @DisplayName("删除用户：存在历史订单的用户禁止物理删除")
    void delete_userWithOrders_shouldThrowConflict() {
        User u = new User();
        u.setId(1L);
        when(userMapper.selectById(1L)).thenReturn(u);
        when(orderMapper.selectCount(any(Wrapper.class))).thenReturn(2L);

        BizException ex = assertThrows(BizException.class, () -> userService.delete(1L));
        assertEquals("USER_HAS_ORDERS", ex.getErrorCode());
        verify(userMapper, never()).deleteById(any(Long.class));
    }

    @Test
    @DisplayName("删除用户：无历史订单时级联清理关联数据并删除账号")
    void delete_cleanUser_shouldCascadeDeleteAndRemoveUser() {
        User u = new User();
        u.setId(9L);
        when(userMapper.selectById(9L)).thenReturn(u);
        when(orderMapper.selectCount(any(Wrapper.class))).thenReturn(0L);

        userService.delete(9L);

        verify(cartMapper).delete(any(Wrapper.class));
        verify(couponMapper).delete(any(Wrapper.class));
        verify(addressMapper).delete(any(Wrapper.class));
        verify(favoriteMapper).delete(any(Wrapper.class));
        verify(userMapper).deleteById(9L);
    }
}
