package com.xiangdian.shop.service;

import com.xiangdian.shop.dto.CheckoutPreviewVO;
import com.xiangdian.shop.dto.OrderVO;
import com.xiangdian.shop.dto.PageResult;
import com.xiangdian.shop.dto.Requests;
import com.xiangdian.shop.entity.Payment;

import java.util.Map;

public interface OrderService {

    CheckoutPreviewVO previewCheckout(Long userId, Requests.CheckoutPreviewRequest request);

    OrderVO createOrder(Long userId, String idempotencyKey, Requests.CreateOrderRequest request);

    PageResult<OrderVO> listOrders(Long userId, String status, int page, int pageSize);

    OrderVO getOrderDetail(Long userId, String orderNo);

    Payment initiatePayment(Long userId, String orderNo, String idempotencyKey, Requests.CreatePaymentRequest request);

    Map<String, Object> handlePaymentNotification(Requests.PaymentNotificationRequest request);

    OrderVO registerShipment(String orderNo, Requests.ShipmentRequest request);

    OrderVO confirmReceipt(Long userId, String orderNo);

    OrderVO cancelOrder(Long userId, String orderNo, String reason);
}
