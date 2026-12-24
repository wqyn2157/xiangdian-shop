package com.xiangdian.shop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiangdian.shop.dto.RefundVO;
import com.xiangdian.shop.entity.RefundRequest;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface RefundRequestMapper extends BaseMapper<RefundRequest> {

    List<RefundVO> selectRefundDetails(
            @Param("status") String status,
            @Param("userId") Long userId,
            @Param("orderId") Long orderId
    );
}
