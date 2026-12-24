package com.xiangdian.shop.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiangdian.shop.common.BizException;
import com.xiangdian.shop.dto.ProductVO;
import com.xiangdian.shop.entity.Favorite;
import com.xiangdian.shop.mapper.FavoriteMapper;
import com.xiangdian.shop.mapper.ProductMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class FavoriteService {

    private final FavoriteMapper favoriteMapper;
    private final ProductMapper productMapper;

    public FavoriteService(FavoriteMapper favoriteMapper, ProductMapper productMapper) {
        this.favoriteMapper = favoriteMapper;
        this.productMapper = productMapper;
    }

    public List<ProductVO> listFavorites(Long userId) {
        return favoriteMapper.selectFavoriteProducts(userId);
    }

    public boolean isFavorited(Long userId, Long productId) {
        return favoriteMapper.selectCount(
                new LambdaQueryWrapper<Favorite>()
                        .eq(Favorite::getUserId, userId)
                        .eq(Favorite::getProductId, productId)
        ) > 0;
    }

    @Transactional(rollbackFor = Exception.class)
    public void addFavorite(Long userId, Long productId) {
        if (productMapper.selectById(productId) == null) {
            throw BizException.notFound("PRODUCT_NOT_FOUND", "商品不存在");
        }
        if (isFavorited(userId, productId)) {
            return;
        }
        Favorite fav = new Favorite();
        fav.setUserId(userId);
        fav.setProductId(productId);
        fav.setCreatedAt(LocalDateTime.now());
        favoriteMapper.insert(fav);
    }

    @Transactional(rollbackFor = Exception.class)
    public void removeFavorite(Long userId, Long productId) {
        favoriteMapper.delete(
                new LambdaQueryWrapper<Favorite>()
                        .eq(Favorite::getUserId, userId)
                        .eq(Favorite::getProductId, productId)
        );
    }
}
