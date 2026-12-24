package com.xiangdian.shop.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiangdian.shop.common.BizException;
import com.xiangdian.shop.dto.Requests;
import com.xiangdian.shop.dto.ReviewVO;
import com.xiangdian.shop.entity.Order;
import com.xiangdian.shop.entity.OrderItem;
import com.xiangdian.shop.entity.Review;
import com.xiangdian.shop.mapper.OrderItemMapper;
import com.xiangdian.shop.mapper.OrderMapper;
import com.xiangdian.shop.mapper.ReviewMapper;
import com.xiangdian.shop.service.ReviewService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
public class ReviewServiceImpl implements ReviewService {

    private final ReviewMapper reviewMapper;
    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;

    public ReviewServiceImpl(ReviewMapper reviewMapper, OrderMapper orderMapper, OrderItemMapper orderItemMapper) {
        this.reviewMapper = reviewMapper;
        this.orderMapper = orderMapper;
        this.orderItemMapper = orderItemMapper;
    }

    @Override
    public List<ReviewVO> listReviews(Long productId, Long orderId, Long userId) {
        return reviewMapper.selectReviewDetails(productId, orderId, userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReviewVO create(Long userId, Requests.ReviewCreateRequest request) {
        Order order = orderMapper.selectOne(
                new LambdaQueryWrapper<Order>().eq(Order::getOrderNo, request.getOrderNo().trim())
        );
        if (order == null || !Objects.equals(order.getUserId(), userId)) {
            throw BizException.notFound("ORDER_NOT_FOUND", "订单不存在");
        }
        if (!"COMPLETED".equals(order.getStatus())) {
            throw BizException.conflict("ORDER_NOT_COMPLETED", "仅已完成订单可发表商品评价");
        }
        Long itemExists = orderItemMapper.selectCount(
                new LambdaQueryWrapper<OrderItem>()
                        .eq(OrderItem::getOrderId, order.getId())
                        .eq(OrderItem::getProductId, request.getProductId())
        );
        if (itemExists == 0) {
            throw BizException.badRequest("PRODUCT_NOT_IN_ORDER", "该商品不在当前订单明细中");
        }
        Long already = reviewMapper.selectCount(
                new LambdaQueryWrapper<Review>()
                        .eq(Review::getOrderId, order.getId())
                        .eq(Review::getProductId, request.getProductId())
                        .eq(Review::getUserId, userId)
        );
        if (already > 0) {
            throw BizException.conflict("REVIEW_ALREADY_EXISTS", "该订单下的此商品已评价过");
        }

        Review review = new Review();
        review.setOrderId(order.getId());
        review.setProductId(request.getProductId());
        review.setUserId(userId);
        review.setRating(request.getRating());
        review.setContent(request.getContent().trim());
        review.setCreatedAt(LocalDateTime.now());
        reviewMapper.insert(review);

        return reviewMapper.selectReviewDetails(request.getProductId(), order.getId(), userId)
                .stream()
                .findFirst()
                .orElseThrow();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long userId, Long id) {
        Review review = reviewMapper.selectById(id);
        if (review == null) {
            throw BizException.notFound("REVIEW_NOT_FOUND", "评价不存在");
        }
        if (userId != null && !Objects.equals(review.getUserId(), userId)) {
            throw BizException.conflict("FORBIDDEN_REVIEW", "仅允许删除本人发表的评价");
        }
        reviewMapper.deleteById(id);
    }
}
