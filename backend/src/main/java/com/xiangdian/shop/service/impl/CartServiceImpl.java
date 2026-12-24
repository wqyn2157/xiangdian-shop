package com.xiangdian.shop.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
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
import com.xiangdian.shop.service.CartService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CartServiceImpl implements CartService {

    private final CartMapper cartMapper;
    private final CartItemMapper cartItemMapper;
    private final ProductMapper productMapper;
    private final UserMapper userMapper;

    public CartServiceImpl(CartMapper cartMapper, CartItemMapper cartItemMapper,
                           ProductMapper productMapper, UserMapper userMapper) {
        this.cartMapper = cartMapper;
        this.cartItemMapper = cartItemMapper;
        this.productMapper = productMapper;
        this.userMapper = userMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Cart ensureCart(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw BizException.notFound("USER_NOT_FOUND", "用户不存在");
        }
        if (!"ACTIVE".equals(user.getStatus())) {
            throw BizException.conflict("USER_DISABLED", "当前用户已被禁用，无法操作购物车");
        }
        Cart cart = cartMapper.selectOne(new LambdaQueryWrapper<Cart>().eq(Cart::getUserId, userId));
        if (cart == null) {
            cart = new Cart();
            cart.setUserId(userId);
            cart.setVersion(1);
            cart.setUpdatedAt(LocalDateTime.now());
            cartMapper.insert(cart);
        }
        return cart;
    }

    @Override
    public CartVO getCart(Long userId) {
        Cart cart = ensureCart(userId);
        return buildCartVO(cart);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CartVO setItemQuantity(Long userId, Long productId, int quantity, Integer expectedVersion) {
        Cart cart = ensureCart(userId);
        checkVersion(cart, expectedVersion);

        Product product = productMapper.selectById(productId);
        if (product == null) {
            throw BizException.notFound("PRODUCT_NOT_FOUND", "商品不存在");
        }
        if (!"ON_SALE".equals(product.getStatus())) {
            throw BizException.conflict("PRODUCT_OFF_SHELF", "该商品已下架");
        }
        if (quantity > product.getStock()) {
            throw BizException.conflict("INSUFFICIENT_STOCK", "超出商品当前可用库存（剩余 " + product.getStock() + " 件）");
        }

        CartItem existing = cartItemMapper.selectOne(
                new LambdaQueryWrapper<CartItem>()
                        .eq(CartItem::getCartId, cart.getId())
                        .eq(CartItem::getProductId, productId)
        );
        LocalDateTime now = LocalDateTime.now();
        if (existing == null) {
            CartItem item = new CartItem();
            item.setCartId(cart.getId());
            item.setProductId(productId);
            item.setQuantity(quantity);
            item.setCreatedAt(now);
            item.setUpdatedAt(now);
            cartItemMapper.insert(item);
        } else {
            existing.setQuantity(quantity);
            existing.setUpdatedAt(now);
            cartItemMapper.updateById(existing);
        }

        bumpVersion(cart);
        return buildCartVO(cart);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CartVO addItem(Long userId, Long productId, int delta) {
        Cart cart = ensureCart(userId);
        CartItem existing = cartItemMapper.selectOne(
                new LambdaQueryWrapper<CartItem>()
                        .eq(CartItem::getCartId, cart.getId())
                        .eq(CartItem::getProductId, productId)
        );
        int targetQty = (existing == null ? 0 : existing.getQuantity()) + delta;
        return setItemQuantity(userId, productId, targetQty, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CartVO removeItem(Long userId, Long productId, Integer expectedVersion) {
        Cart cart = ensureCart(userId);
        checkVersion(cart, expectedVersion);

        cartItemMapper.delete(
                new LambdaQueryWrapper<CartItem>()
                        .eq(CartItem::getCartId, cart.getId())
                        .eq(CartItem::getProductId, productId)
        );
        bumpVersion(cart);
        return buildCartVO(cart);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CartVO clearCart(Long userId) {
        Cart cart = ensureCart(userId);
        cartItemMapper.delete(new LambdaQueryWrapper<CartItem>().eq(CartItem::getCartId, cart.getId()));
        bumpVersion(cart);
        return buildCartVO(cart);
    }

    private void checkVersion(Cart cart, Integer expectedVersion) {
        if (expectedVersion != null && !expectedVersion.equals(cart.getVersion())) {
            throw BizException.conflict("CART_VERSION_CONFLICT", "购物车已在其他端更新，请刷新后重试");
        }
    }

    private void bumpVersion(Cart cart) {
        cart.setVersion(cart.getVersion() + 1);
        cart.setUpdatedAt(LocalDateTime.now());
        cartMapper.updateById(cart);
    }

    private CartVO buildCartVO(Cart cart) {
        List<CartVO.CartItemVO> items = cartItemMapper.selectItemsWithProduct(cart.getId());
        int totalCount = items.stream().mapToInt(CartVO.CartItemVO::getQuantity).sum();
        int totalFen = items.stream().mapToInt(CartVO.CartItemVO::getLineTotalFen).sum();

        CartVO vo = new CartVO();
        vo.setCartId(cart.getId());
        vo.setUserId(cart.getUserId());
        vo.setVersion(cart.getVersion());
        vo.setTotalCount(totalCount);
        vo.setTotalFen(totalFen);
        vo.setItems(items);
        return vo;
    }
}
