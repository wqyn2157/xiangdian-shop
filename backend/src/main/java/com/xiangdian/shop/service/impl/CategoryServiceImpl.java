package com.xiangdian.shop.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiangdian.shop.common.BizException;
import com.xiangdian.shop.dto.Requests;
import com.xiangdian.shop.entity.Category;
import com.xiangdian.shop.entity.Product;
import com.xiangdian.shop.mapper.CategoryMapper;
import com.xiangdian.shop.mapper.ProductMapper;
import com.xiangdian.shop.service.CategoryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CategoryServiceImpl implements CategoryService {

    private final CategoryMapper categoryMapper;
    private final ProductMapper productMapper;

    public CategoryServiceImpl(CategoryMapper categoryMapper, ProductMapper productMapper) {
        this.categoryMapper = categoryMapper;
        this.productMapper = productMapper;
    }

    @Override
    public List<Category> listAll() {
        return categoryMapper.selectList(
                new LambdaQueryWrapper<Category>().orderByAsc(Category::getSortOrder, Category::getId)
        );
    }

    @Override
    public Category getById(Long id) {
        Category category = categoryMapper.selectById(id);
        if (category == null) {
            throw BizException.notFound("CATEGORY_NOT_FOUND", "商品分类不存在");
        }
        return category;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Category create(Requests.CategoryRequest request) {
        Long exists = categoryMapper.selectCount(
                new LambdaQueryWrapper<Category>().eq(Category::getName, request.getName().trim())
        );
        if (exists > 0) {
            throw BizException.conflict("CATEGORY_EXISTS", "分类名称已存在");
        }
        Category category = new Category();
        category.setName(request.getName().trim());
        category.setIcon(request.getIcon() == null || request.getIcon().isBlank() ? "•" : request.getIcon().trim());
        category.setSortOrder(request.getSortOrder() == null ? 0 : request.getSortOrder());
        category.setCreatedAt(LocalDateTime.now());
        categoryMapper.insert(category);
        return category;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Category update(Long id, Requests.CategoryRequest request) {
        Category existing = getById(id);
        Long duplicate = categoryMapper.selectCount(
                new LambdaQueryWrapper<Category>()
                        .eq(Category::getName, request.getName().trim())
                        .ne(Category::getId, id)
        );
        if (duplicate > 0) {
            throw BizException.conflict("CATEGORY_EXISTS", "分类名称已存在");
        }
        existing.setName(request.getName().trim());
        if (request.getIcon() != null && !request.getIcon().isBlank()) {
            existing.setIcon(request.getIcon().trim());
        }
        if (request.getSortOrder() != null) {
            existing.setSortOrder(request.getSortOrder());
        }
        categoryMapper.updateById(existing);
        return existing;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        getById(id);
        Long usedCount = productMapper.selectCount(
                new LambdaQueryWrapper<Product>().eq(Product::getCategoryId, id)
        );
        if (usedCount > 0) {
            throw BizException.conflict("CATEGORY_IN_USE", "该分类下仍有商品，无法删除");
        }
        categoryMapper.deleteById(id);
    }
}
