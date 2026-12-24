package com.xiangdian.shop.service;

import com.xiangdian.shop.dto.Requests;
import com.xiangdian.shop.dto.ReviewVO;

import java.util.List;

public interface ReviewService {

    List<ReviewVO> listReviews(Long productId, Long orderId, Long userId);

    ReviewVO create(Long userId, Requests.ReviewCreateRequest request);

    void delete(Long userId, Long id);
}
