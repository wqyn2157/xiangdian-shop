package com.xiangdian.shop.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiangdian.shop.common.BizException;
import com.xiangdian.shop.dto.PageResult;
import com.xiangdian.shop.dto.ProductVO;
import com.xiangdian.shop.dto.Requests;
import com.xiangdian.shop.entity.Product;
import com.xiangdian.shop.mapper.CategoryMapper;
import com.xiangdian.shop.mapper.ProductMapper;
import com.xiangdian.shop.service.ProductService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Set;

@Service
public class ProductServiceImpl implements ProductService {

    private static final Set<String> VALID_STATUS = Set.of("ON_SALE", "OFF_SHELF");

    private final ProductMapper productMapper;
    private final CategoryMapper categoryMapper;

    public ProductServiceImpl(ProductMapper productMapper, CategoryMapper categoryMapper) {
        this.productMapper = productMapper;
        this.categoryMapper = categoryMapper;
    }

    @Override
    public PageResult<ProductVO> pageProducts(String keyword, Long categoryId, String categoryName,
                                              String status, boolean includeAll, Integer minPriceFen,
                                              Integer maxPriceFen, String sort, int page, int pageSize) {
        int safePage = Math.max(1, page);
        int safeSize = Math.min(100, Math.max(1, pageSize));
        String effectiveStatus = includeAll ? status : (status == null || status.isBlank() ? "ON_SALE" : status);
        IPage<ProductVO> result = productMapper.selectProductPage(
                new Page<>(safePage, safeSize),
                keyword == null ? null : keyword.trim(),
                categoryId,
                categoryName == null ? null : categoryName.trim(),
                effectiveStatus,
                minPriceFen,
                maxPriceFen,
                sort == null ? null : sort.trim()
        );
        return new PageResult<>(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override
    public ProductVO getDetail(Long id) {
        ProductVO vo = productMapper.selectProductDetail(id);
        if (vo == null) {
            throw BizException.notFound("PRODUCT_NOT_FOUND", "商品不存在");
        }
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProductVO create(Requests.ProductRequest request) {
        validateCategoryAndPrice(request);
        Product product = new Product();
        product.setCategoryId(request.getCategoryId());
        product.setName(request.getName().trim());
        product.setDescription(request.getDescription() == null ? "" : request.getDescription().trim());
        product.setPriceFen(request.getPriceFen());
        product.setOldPriceFen(request.getOldPriceFen());
        product.setEmoji(request.getEmoji() == null || request.getEmoji().isBlank() ? "🎁" : request.getEmoji().trim());
        product.setArtColor(request.getArtColor() == null || request.getArtColor().isBlank() ? "#f4efff" : request.getArtColor().trim());
        product.setStock(request.getStock());
        product.setSalesCount(0);
        String status = request.getStatus() == null || request.getStatus().isBlank() ? "ON_SALE" : request.getStatus().trim().toUpperCase();
        if (!VALID_STATUS.contains(status)) {
            throw BizException.badRequest("INVALID_STATUS", "商品状态仅支持 ON_SALE 或 OFF_SHELF");
        }
        product.setStatus(status);
        LocalDateTime now = LocalDateTime.now();
        product.setCreatedAt(now);
        product.setUpdatedAt(now);
        productMapper.insert(product);
        return getDetail(product.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProductVO update(Long id, Requests.ProductRequest request) {
        Product existing = productMapper.selectById(id);
        if (existing == null) {
            throw BizException.notFound("PRODUCT_NOT_FOUND", "商品不存在");
        }
        validateCategoryAndPrice(request);
        existing.setCategoryId(request.getCategoryId());
        existing.setName(request.getName().trim());
        existing.setDescription(request.getDescription() == null ? "" : request.getDescription().trim());
        existing.setPriceFen(request.getPriceFen());
        existing.setOldPriceFen(request.getOldPriceFen());
        if (request.getEmoji() != null && !request.getEmoji().isBlank()) {
            existing.setEmoji(request.getEmoji().trim());
        }
        if (request.getArtColor() != null && !request.getArtColor().isBlank()) {
            existing.setArtColor(request.getArtColor().trim());
        }
        existing.setStock(request.getStock());
        if (request.getStatus() != null && !request.getStatus().isBlank()) {
            String status = request.getStatus().trim().toUpperCase();
            if (!VALID_STATUS.contains(status)) {
                throw BizException.badRequest("INVALID_STATUS", "商品状态仅支持 ON_SALE 或 OFF_SHELF");
            }
            existing.setStatus(status);
        }
        existing.setUpdatedAt(LocalDateTime.now());
        productMapper.updateById(existing);
        return getDetail(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProductVO updateStatus(Long id, String status) {
        Product existing = productMapper.selectById(id);
        if (existing == null) {
            throw BizException.notFound("PRODUCT_NOT_FOUND", "商品不存在");
        }
        String normalized = status == null ? "" : status.trim().toUpperCase();
        if (!VALID_STATUS.contains(normalized)) {
            throw BizException.badRequest("INVALID_STATUS", "商品状态仅支持 ON_SALE 或 OFF_SHELF");
        }
        existing.setStatus(normalized);
        existing.setUpdatedAt(LocalDateTime.now());
        productMapper.updateById(existing);
        return getDetail(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Product existing = productMapper.selectById(id);
        if (existing == null) {
            throw BizException.notFound("PRODUCT_NOT_FOUND", "商品不存在");
        }
        productMapper.deleteById(id);
    }

    private void validateCategoryAndPrice(Requests.ProductRequest request) {
        if (categoryMapper.selectById(request.getCategoryId()) == null) {
            throw BizException.badRequest("CATEGORY_NOT_FOUND", "所属商品分类不存在");
        }
        if (request.getOldPriceFen() < request.getPriceFen()) {
            throw BizException.badRequest("INVALID_PRICE", "商品原价不能低于现价");
        }
    }
}
