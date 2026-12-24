package com.xiangdian.shop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiangdian.shop.dto.ReviewVO;
import com.xiangdian.shop.entity.Review;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ReviewMapper extends BaseMapper<Review> {

    List<ReviewVO> selectReviewDetails(
            @Param("productId") Long productId,
            @Param("orderId") Long orderId,
            @Param("userId") Long userId
    );
}
