package com.xiangdian.shop.service;

import com.xiangdian.shop.dto.CartVO;
import com.xiangdian.shop.entity.Cart;

public interface CartService {

    Cart ensureCart(Long userId);

    CartVO getCart(Long userId);

    CartVO setItemQuantity(Long userId, Long productId, int quantity, Integer expectedVersion);

    CartVO addItem(Long userId, Long productId, int delta);

    CartVO removeItem(Long userId, Long productId, Integer expectedVersion);

    CartVO clearCart(Long userId);
}
