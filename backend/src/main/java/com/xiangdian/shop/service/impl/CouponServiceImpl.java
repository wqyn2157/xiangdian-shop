package com.xiangdian.shop.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiangdian.shop.common.BizException;
import com.xiangdian.shop.dto.Requests;
import com.xiangdian.shop.entity.Coupon;
import com.xiangdian.shop.mapper.CouponMapper;
import com.xiangdian.shop.mapper.UserMapper;
import com.xiangdian.shop.service.CouponService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
public class CouponServiceImpl implements CouponService {

    private static final Set<String> ALLOWED_STATUS = Set.of("AVAILABLE", "USED", "EXPIRED");

    private final CouponMapper couponMapper;
    private final UserMapper userMapper;

    public CouponServiceImpl(CouponMapper couponMapper, UserMapper userMapper) {
        this.couponMapper = couponMapper;
        this.userMapper = userMapper;
    }

    @Override
    public List<Coupon> listByUser(Long userId, String status) {
        LambdaQueryWrapper<Coupon> query = new LambdaQueryWrapper<>();
        if (userId != null) {
            query.eq(Coupon::getUserId, userId);
        }
        if (status != null && !status.isBlank()) {
            query.eq(Coupon::getStatus, status.trim().toUpperCase());
        }
        query.orderByAsc(Coupon::getId);
        return couponMapper.selectList(query);
    }

    @Override
    public Coupon getById(Long id) {
        Coupon coupon = couponMapper.selectById(id);
        if (coupon == null) {
            throw BizException.notFound("COUPON_NOT_FOUND", "优惠券不存在");
        }
        return coupon;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Coupon create(Requests.CouponCreateRequest request) {
        if (userMapper.selectById(request.getUserId()) == null) {
            throw BizException.notFound("USER_NOT_FOUND", "目标用户不存在");
        }
        Long dup = couponMapper.selectCount(
                new LambdaQueryWrapper<Coupon>().eq(Coupon::getCode, request.getCode().trim())
        );
        if (dup > 0) {
            throw BizException.conflict("COUPON_CODE_EXISTS", "优惠券编码已存在");
        }
        Coupon coupon = new Coupon();
        coupon.setUserId(request.getUserId());
        coupon.setCode(request.getCode().trim());
        coupon.setTitle(request.getTitle().trim());
        coupon.setDiscountFen(request.getDiscountFen());
        coupon.setMinSpendFen(request.getMinSpendFen());
        coupon.setStatus("AVAILABLE");
        LocalDateTime now = LocalDateTime.now();
        coupon.setExpiredAt(request.getExpiredAt() == null ? now.plusDays(90) : request.getExpiredAt());
        coupon.setCreatedAt(now);
        couponMapper.insert(coupon);
        return coupon;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Coupon updateStatus(Long id, String status) {
        Coupon coupon = getById(id);
        String next = status == null ? "" : status.trim().toUpperCase();
        if (!ALLOWED_STATUS.contains(next)) {
            throw BizException.badRequest("INVALID_COUPON_STATUS", "优惠券状态仅支持 AVAILABLE/USED/EXPIRED");
        }
        coupon.setStatus(next);
        couponMapper.updateById(coupon);
        return coupon;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Coupon coupon = getById(id);
        if ("USED".equals(coupon.getStatus())) {
            throw BizException.conflict("COUPON_USED", "已核销优惠券不允许删除");
        }
        couponMapper.deleteById(id);
    }
}
