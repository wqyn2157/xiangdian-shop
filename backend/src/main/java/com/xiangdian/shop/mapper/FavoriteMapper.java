package com.xiangdian.shop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiangdian.shop.dto.ProductVO;
import com.xiangdian.shop.entity.Favorite;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface FavoriteMapper extends BaseMapper<Favorite> {

    List<ProductVO> selectFavoriteProducts(@Param("userId") Long userId);
}
