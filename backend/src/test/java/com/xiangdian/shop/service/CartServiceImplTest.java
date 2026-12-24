package com.xiangdian.shop.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.xiangdian.shop.common.BizException;
import com.xiangdian.shop.dto.CartVO;
import com.xiangdian.shop.entity.Cart;
import com.xiangdian.shop.entity.CartItem;
import com.xiangdian.shop.entity.Product;
import com.xiangdian.shop.entity.User;
import com.xiangdian.shop.mapper.CartItemMapper;
import com.xiangdian.shop.mapper.CartMapper;
import com.xiangdian.shop.mapper.ProductMapper;
import com.xiangdian.shop.mapper.UserMapper;
import com.xiangdian.shop.service.impl.CartServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("购物车核心业务单元测试 (CartServiceImpl)")
class CartServiceImplTest {

    @Mock
    private CartMapper cartMapper;

    @Mock
    private CartItemMapper cartItemMapper;

    @Mock
    private ProductMapper productMapper;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private CartServiceImpl cartService;

    private User activeUser(Long id) {
        User u = new User();
        u.setId(id);
        u.setStatus("ACTIVE");
        return u;
    }

    private Cart userCart(Long cartId, Long userId, int version) {
        Cart c = new Cart();
        c.setId(cartId);
        c.setUserId(userId);
        c.setVersion(version);
        return c;
    }

    @Test
    @DisplayName("获取购物车：被禁用用户不允许操作购物车")
    void ensureCart_disabledUser_shouldThrowConflict() {
        User locked = new User();
        locked.setId(3L);
        locked.setStatus("DISABLED");
        when(userMapper.selectById(3L)).thenReturn(locked);

        BizException ex = assertThrows(BizException.class, () -> cartService.ensureCart(3L));
        assertEquals("USER_DISABLED", ex.getErrorCode());
    }

    @Test
    @DisplayName("设置购物项数量：正常新增购物项并递增乐观锁版本号与合计金额")
    void setItemQuantity_newItem_shouldInsertBumpVersionAndCalculateTotals() {
        when(userMapper.selectById(1L)).thenReturn(activeUser(1L));
        Cart cart = userCart(10L, 1L, 1);
        when(cartMapper.selectOne(any(Wrapper.class))).thenReturn(cart);

        Product prod = new Product();
        prod.setId(2L);
        prod.setStatus("ON_SALE");
        prod.setStock(15);
        when(productMapper.selectById(2L)).thenReturn(prod);
        when(cartItemMapper.selectOne(any(Wrapper.class))).thenReturn(null);

        CartVO.CartItemVO itemVo = new CartVO.CartItemVO();
        itemVo.setProductId(2L);
        itemVo.setProductName("山野玻璃水杯");
        itemVo.setUnitPriceFen(4500);
        itemVo.setQuantity(2);
        itemVo.setLineTotalFen(9000);
        when(cartItemMapper.selectItemsWithProduct(10L)).thenReturn(List.of(itemVo));

        CartVO result = cartService.setItemQuantity(1L, 2L, 2, 1);

        assertEquals(2, result.getVersion());
        assertEquals(2, result.getTotalCount());
        assertEquals(9000, result.getTotalFen());
        verify(cartItemMapper).insert(any(CartItem.class));
        verify(cartMapper).updateById(cart);
    }

    @Test
    @DisplayName("设置购物项数量：版本号不一致时触发 CART_VERSION_CONFLICT")
    void setItemQuantity_versionMismatch_shouldThrowConflict() {
        when(userMapper.selectById(1L)).thenReturn(activeUser(1L));
        when(cartMapper.selectOne(any(Wrapper.class))).thenReturn(userCart(10L, 1L, 5));

        BizException ex = assertThrows(BizException.class, () -> cartService.setItemQuantity(1L, 2L, 1, 3));
        assertEquals("CART_VERSION_CONFLICT", ex.getErrorCode());
        verify(productMapper, never()).selectById(any());
    }

    @Test
    @DisplayName("设置购物项数量：超出库存时抛出 INSUFFICIENT_STOCK")
    void setItemQuantity_exceedStock_shouldThrowInsufficientStock() {
        when(userMapper.selectById(1L)).thenReturn(activeUser(1L));
        when(cartMapper.selectOne(any(Wrapper.class))).thenReturn(userCart(10L, 1L, 1));

        Product prod = new Product();
        prod.setId(2L);
        prod.setStatus("ON_SALE");
        prod.setStock(3);
        when(productMapper.selectById(2L)).thenReturn(prod);

        BizException ex = assertThrows(BizException.class, () -> cartService.setItemQuantity(1L, 2L, 5, 1));
        assertEquals("INSUFFICIENT_STOCK", ex.getErrorCode());
        verify(cartItemMapper, never()).insert(any(CartItem.class));
    }

    @Test
    @DisplayName("设置购物项数量：已下架商品禁止加入购物车")
    void setItemQuantity_offShelfProduct_shouldThrowConflict() {
        when(userMapper.selectById(1L)).thenReturn(activeUser(1L));
        when(cartMapper.selectOne(any(Wrapper.class))).thenReturn(userCart(10L, 1L, 1));

        Product prod = new Product();
        prod.setId(6L);
        prod.setStatus("OFF_SHELF");
        prod.setStock(10);
        when(productMapper.selectById(6L)).thenReturn(prod);

        BizException ex = assertThrows(BizException.class, () -> cartService.setItemQuantity(1L, 6L, 1, 1));
        assertEquals("PRODUCT_OFF_SHELF", ex.getErrorCode());
    }
}
