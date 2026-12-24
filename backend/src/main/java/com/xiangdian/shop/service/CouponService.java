package com.xiangdian.shop.service;

import com.xiangdian.shop.dto.Requests;
import com.xiangdian.shop.entity.Coupon;

import java.util.List;

public interface CouponService {

    List<Coupon> listByUser(Long userId, String status);

    Coupon getById(Long id);

    Coupon create(Requests.CouponCreateRequest request);

    Coupon updateStatus(Long id, String status);

    void delete(Long id);
}
