package com.xiangdian.shop.service;

import com.xiangdian.shop.dto.PageResult;
import com.xiangdian.shop.dto.ProductVO;
import com.xiangdian.shop.dto.Requests;

public interface ProductService {

    PageResult<ProductVO> pageProducts(String keyword, Long categoryId, String categoryName,
                                       String status, boolean includeAll, Integer minPriceFen,
                                       Integer maxPriceFen, String sort, int page, int pageSize);

    ProductVO getDetail(Long id);

    ProductVO create(Requests.ProductRequest request);

    ProductVO update(Long id, Requests.ProductRequest request);

    ProductVO updateStatus(Long id, String status);

    void delete(Long id);
}
