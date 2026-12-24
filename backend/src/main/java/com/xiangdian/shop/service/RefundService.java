package com.xiangdian.shop.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiangdian.shop.common.BizException;
import com.xiangdian.shop.dto.ExtraRequests;
import com.xiangdian.shop.dto.RefundVO;
import com.xiangdian.shop.entity.Order;
import com.xiangdian.shop.entity.OrderItem;
import com.xiangdian.shop.entity.RefundRequest;
import com.xiangdian.shop.mapper.OrderItemMapper;
import com.xiangdian.shop.mapper.OrderMapper;
import com.xiangdian.shop.mapper.ProductMapper;
import com.xiangdian.shop.mapper.RefundRequestMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class RefundService {

    private static final Set<String> REFUNDABLE_STATUS = Set.of("PAID", "SHIPPED", "COMPLETED");
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final RefundRequestMapper refundMapper;
    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final ProductMapper productMapper;

    public RefundService(RefundRequestMapper refundMapper, OrderMapper orderMapper,
                         OrderItemMapper orderItemMapper, ProductMapper productMapper) {
        this.refundMapper = refundMapper;
        this.orderMapper = orderMapper;
        this.orderItemMapper = orderItemMapper;
        this.productMapper = productMapper;
    }

    public List<RefundVO> listForUser(Long userId) {
        return refundMapper.selectRefundDetails(null, userId, null);
    }

    public List<RefundVO> listAll(String status) {
        String effective = (status == null || status.isBlank() || "ALL".equalsIgnoreCase(status))
                ? null : status.trim().toUpperCase();
        return refundMapper.selectRefundDetails(effective, null, null);
    }

    @Transactional(rollbackFor = Exception.class)
    public RefundVO apply(Long userId, String orderNo, ExtraRequests.RefundApplyRequest req) {
        Order order = orderMapper.selectOne(new LambdaQueryWrapper<Order>().eq(Order::getOrderNo, orderNo));
        if (order == null || !Objects.equals(order.getUserId(), userId)) {
            throw BizException.notFound("ORDER_NOT_FOUND", "订单不存在");
        }
        if (!REFUNDABLE_STATUS.contains(order.getStatus())) {
            throw BizException.conflict("ORDER_NOT_REFUNDABLE", "当前订单状态不支持申请退款：" + order.getStatus());
        }
        Long pending = refundMapper.selectCount(
                new LambdaQueryWrapper<RefundRequest>()
                        .eq(RefundRequest::getOrderId, order.getId())
                        .eq(RefundRequest::getStatus, "PENDING")
        );
        if (pending > 0) {
            throw BizException.conflict("REFUND_ALREADY_PENDING", "该订单已有待审核的售后申请，请耐心等待商家处理");
        }

        RefundRequest refund = new RefundRequest();
        refund.setRefundNo("RF" + LocalDateTime.now().format(FMT) + ThreadLocalRandom.current().nextInt(100, 999));
        refund.setOrderId(order.getId());
        refund.setUserId(userId);
        refund.setAmountFen(order.getPayableFen());
        refund.setReason(req.getReason().trim());
        refund.setStatus("PENDING");
        refund.setCreatedAt(LocalDateTime.now());
        refundMapper.insert(refund);

        return refundMapper.selectRefundDetails(null, userId, order.getId()).stream()
                .filter(r -> r.getRefundNo().equals(refund.getRefundNo()))
                .findFirst()
                .orElseThrow();
    }

    @Transactional(rollbackFor = Exception.class)
    public RefundVO decide(String refundNo, ExtraRequests.RefundDecisionRequest req) {
        RefundRequest refund = refundMapper.selectOne(
                new LambdaQueryWrapper<RefundRequest>().eq(RefundRequest::getRefundNo, refundNo)
        );
        if (refund == null) {
            throw BizException.notFound("REFUND_NOT_FOUND", "售后退款单不存在");
        }
        if (!"PENDING".equals(refund.getStatus())) {
            throw BizException.conflict("REFUND_ALREADY_HANDLED", "该售后单已处理完成，不能重复审核");
        }
        String action = req.getAction().trim().toUpperCase();
        LocalDateTime now = LocalDateTime.now();

        if ("APPROVE".equals(action)) {
            Order order = orderMapper.selectById(refund.getOrderId());
            if (order == null) {
                throw BizException.notFound("ORDER_NOT_FOUND", "关联订单不存在");
            }
            if (!REFUNDABLE_STATUS.contains(order.getStatus())) {
                throw BizException.conflict("ORDER_STATUS_CONFLICT", "关联订单状态已变化，无法退款");
            }
            List<OrderItem> items = orderItemMapper.selectList(
                    new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, order.getId())
            );
            for (OrderItem item : items) {
                productMapper.restoreStock(item.getProductId(), item.getQuantity());
            }
            order.setStatus("REFUNDED");
            order.setUpdatedAt(now);
            orderMapper.updateById(order);

            refund.setStatus("APPROVED");
            refund.setMerchantRemark(req.getRemark() == null || req.getRemark().isBlank()
                    ? "商家已同意退款，款项原路退回" : req.getRemark().trim());
            refund.setHandledAt(now);
            refundMapper.updateById(refund);
        } else if ("REJECT".equals(action)) {
            refund.setStatus("REJECTED");
            refund.setMerchantRemark(req.getRemark() == null || req.getRemark().isBlank()
                    ? "不符合退款条件，已驳回申请" : req.getRemark().trim());
            refund.setHandledAt(now);
            refundMapper.updateById(refund);
        } else {
            throw BizException.badRequest("INVALID_ACTION", "审核操作仅支持 APPROVE 或 REJECT");
        }

        return refundMapper.selectRefundDetails(null, null, refund.getOrderId()).stream()
                .filter(r -> r.getRefundNo().equals(refundNo))
                .findFirst()
                .orElseThrow();
    }
}
