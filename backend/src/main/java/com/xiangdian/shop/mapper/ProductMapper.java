package com.xiangdian.shop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiangdian.shop.dto.ProductVO;
import com.xiangdian.shop.entity.Product;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ProductMapper extends BaseMapper<Product> {

    IPage<ProductVO> selectProductPage(
            Page<ProductVO> page,
            @Param("keyword") String keyword,
            @Param("categoryId") Long categoryId,
            @Param("categoryName") String categoryName,
            @Param("status") String status,
            @Param("minPriceFen") Integer minPriceFen,
            @Param("maxPriceFen") Integer maxPriceFen,
            @Param("sort") String sort
    );

    ProductVO selectProductDetail(@Param("id") Long id);

    int deductStock(@Param("id") Long id, @Param("qty") int qty);

    int restoreStock(@Param("id") Long id, @Param("qty") int qty);
}
