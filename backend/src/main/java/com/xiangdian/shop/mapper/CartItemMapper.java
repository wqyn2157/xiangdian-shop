package com.xiangdian.shop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiangdian.shop.dto.CartVO;
import com.xiangdian.shop.entity.CartItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CartItemMapper extends BaseMapper<CartItem> {

    List<CartVO.CartItemVO> selectItemsWithProduct(@Param("cartId") Long cartId);
}
