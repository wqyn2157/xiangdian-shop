<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import {
  applyRefund,
  cancelOrder,
  confirmReceipt,
  createReview,
  getOrderDetail,
  initiatePayment,
  notifyPaymentResult
} from '../services/shopService.js';
import { useShop } from '../composables/useShop.js';
import { moneyFen } from '../utils/money.js';

const route = useRoute();
const router = useRouter();
const { isLoggedIn, isMerchant, refreshProfile, showToast } = useShop();

const STATUS_TEXT = {
  PENDING_PAYMENT: '待付款',
  PAID: '待发货',
  SHIPPED: '待收货',
  COMPLETED: '已完成',
  REFUNDED: '已退款',
  CANCELLED: '已取消'
};

const REFUND_TEXT = {
  PENDING: '待商家审核',
  APPROVED: '已同意退款',
  REJECTED: '已驳回'
};

const order = ref(null);
const loading = ref(true);
const busy = ref(false);
const notice = ref('');
const showRefundBox = ref(false);
const refundReason = ref('');

const reviewForm = reactive({
  productId: null,
  rating: 5,
  content: ''
});

const hasPendingRefund = computed(() =>
  (order.value?.refunds || []).some(r => r.status === 'PENDING')
);

const canApplyRefund = computed(() =>
  order.value && ['PAID', 'SHIPPED', 'COMPLETED'].includes(order.value.status) && !hasPendingRefund.value
);

async function load() {
  if (!isLoggedIn.value) {
    loading.value = false;
    return;
  }
  loading.value = true;
  try {
    order.value = await getOrderDetail(route.params.orderNo);
    if (order.value?.items?.length && !reviewForm.productId) {
      reviewForm.productId = order.value.items[0].productId;
    }
  } catch (error) {
    order.value = null;
    showToast(error.message || '订单加载失败');
  } finally {
    loading.value = false;
  }
}

async function runAction(fn, okMsg) {
  busy.value = true;
  notice.value = '';
  try {
    await fn();
    await Promise.all([load(), refreshProfile()]);
    if (okMsg) showToast(okMsg);
  } catch (error) {
    notice.value = error.message || '操作失败';
    showToast(notice.value);
  } finally {
    busy.value = false;
  }
}

function handlePay(success) {
  return runAction(async () => {
    const payKey = `pay-${order.value.orderNo}-${Date.now()}`;
    const payment = await initiatePayment(order.value.orderNo, 'WECHAT', payKey);
    await notifyPaymentResult({
      paymentNo: payment.paymentNo,
      providerTxnId: `WX-${Date.now()}`,
      result: success ? 'SUCCESS' : 'FAILED',
      amountFen: order.value.payableFen
    });
    if (!success) {
      notice.value = '已模拟支付失败，订单仍为待付款状态，可重新支付。';
    }
  }, success ? '支付成功，等待商家履约发货' : '模拟支付失败');
}

function handleReceipt() {
  return runAction(async () => {
    await confirmReceipt(order.value.orderNo);
  }, '确认收货成功，订单已完成');
}

function handleCancel() {
  return runAction(async () => {
    await cancelOrder(order.value.orderNo, '顾客在订单页主动取消');
  }, '订单已取消，库存与优惠券已回补');
}

function handleRefundApply() {
  if (refundReason.value.trim().length < 2) {
    notice.value = '请至少填写 2 个字的退款原因';
    return;
  }
  return runAction(async () => {
    await applyRefund(order.value.orderNo, refundReason.value.trim());
    refundReason.value = '';
    showRefundBox.value = false;
  }, '售后退款申请已提交，等待商家审核');
}

function handleReview() {
  if (reviewForm.content.trim().length < 2) {
    notice.value = '请至少输入 2 个字的评价内容';
    return;
  }
  return runAction(async () => {
    await createReview({
      orderNo: order.value.orderNo,
      productId: reviewForm.productId,
      rating: reviewForm.rating,
      content: reviewForm.content.trim()
    });
    reviewForm.content = '';
  }, '评价提交成功');
}

onMounted(load);
watch(() => route.params.orderNo, load);
</script>

<template>
  <button class="back-btn" @click="router.push('/orders')">‹ 返回订单列表</button>

  <div v-if="!isLoggedIn" class="empty">
    <b>请先登录后查看订单详情</b>
    <button class="primary-btn" style="margin-top: 12px;" @click="router.push('/login')">去登录</button>
  </div>
  <div v-else-if="loading" class="empty">正在加载订单详情...</div>
  <template v-else-if="order">
    <section class="status-banner">
      <div class="panel-row">
        <span class="sub-meta">订单号 {{ order.orderNo }}</span>
        <strong>{{ STATUS_TEXT[order.status] || order.status }}</strong>
      </div>
      <h2>{{ moneyFen(order.payableFen) }}</h2>
      <p class="sub-meta">下单时间：{{ order.createdAt }}</p>
      <p v-if="order.cancelReason" class="sub-meta">取消原因：{{ order.cancelReason }}</p>
    </section>

    <div v-if="notice" class="error-box">{{ notice }}</div>

    <section class="panel-card">
      <h3>商品明细</h3>
      <div v-for="item in order.items" :key="item.id" class="order-line">
        <span>{{ item.emoji }} {{ item.productName }} × {{ item.quantity }}</span>
        <strong>{{ moneyFen(item.lineTotalFen) }}</strong>
      </div>
      <div class="order-line" v-if="order.discountFen > 0">
        <span>优惠券抵扣</span>
        <span>-{{ moneyFen(order.discountFen) }}</span>
      </div>
    </section>

    <section class="panel-card">
      <h3>收货信息快照</h3>
      <p><strong>{{ order.recipient }}</strong> · {{ order.phone }}</p>
      <p class="sub-meta">{{ order.address }}</p>
    </section>

    <section class="panel-card" v-if="order.shipment">
      <h3>物流信息</h3>
      <p><strong>{{ order.shipment.carrier }}</strong> · {{ order.shipment.trackingNo }}</p>
      <p class="sub-meta">状态：{{ order.shipment.status === 'DELIVERED' ? '已签收' : '运输中' }} · 发货时间：{{ order.shipment.shippedAt }}</p>
    </section>

    <section class="panel-card" v-if="order.refunds?.length">
      <h3>售后退款进度</h3>
      <div v-for="rf in order.refunds" :key="rf.refundNo" class="review-item">
        <div class="panel-row">
          <strong>{{ rf.refundNo }}</strong>
          <span class="status-pill" :class="{ danger: rf.status === 'REJECTED' }">{{ REFUND_TEXT[rf.status] || rf.status }}</span>
        </div>
        <p class="review-text">退款金额：{{ moneyFen(rf.amountFen) }} · 原因：{{ rf.reason }}</p>
        <p v-if="rf.merchantRemark" class="sub-meta">商家处理意见：{{ rf.merchantRemark }}</p>
        <small class="sub-meta">申请时间：{{ rf.createdAt }}</small>
      </div>
    </section>

    <section class="panel-card" v-if="order.status === 'PENDING_PAYMENT'">
      <h3>待付款操作</h3>
      <div class="action-stack">
        <button id="paySuccessBtn" class="primary-btn" :disabled="busy" @click="handlePay(true)">模拟微信付款</button>
        <button id="payFailBtn" class="secondary-btn" :disabled="busy" @click="handlePay(false)">演示付款失败</button>
        <button id="cancelOrderBtn" class="secondary-btn" :disabled="busy" @click="handleCancel">取消订单</button>
      </div>
    </section>

    <section class="panel-card" v-if="order.status === 'PAID'">
      <h3>等待商家发货</h3>
      <p class="sub-meta">商家角色登录工作台后可为本订单登记快递单号并发货。</p>
      <button v-if="isMerchant" class="secondary-btn" style="margin-top: 8px;" @click="router.push('/admin')">前往商家工作台发货 ›</button>
    </section>

    <section class="panel-card" v-if="order.status === 'SHIPPED'">
      <h3>收货确认</h3>
      <button id="receiptOrderBtn" class="primary-btn" :disabled="busy" @click="handleReceipt">确认收货</button>
    </section>

    <section class="panel-card" v-if="canApplyRefund">
      <div class="panel-row">
        <h3 style="margin: 0;">售后服务</h3>
        <button id="openRefundBtn" class="text-btn danger-text" @click="showRefundBox = !showRefundBox">
          {{ showRefundBox ? '收起' : '申请退款' }}
        </button>
      </div>
      <div v-if="showRefundBox" style="margin-top: 10px;">
        <label class="field-label">退款原因
          <input id="refundReasonInput" v-model="refundReason" placeholder="请说明退款原因（至少 2 字）" />
        </label>
        <button id="submitRefundBtn" class="primary-btn" style="margin-top: 10px;" :disabled="busy" @click="handleRefundApply">
          提交售后退款申请（{{ moneyFen(order.payableFen) }}）
        </button>
      </div>
    </section>

    <section class="panel-card" v-if="order.status === 'COMPLETED'">
      <h3>商品评价</h3>
      <div v-if="order.reviews?.length" style="margin-bottom: 12px;">
        <div v-for="rev in order.reviews" :key="rev.id" class="review-item">
          <div class="panel-row">
            <strong>{{ rev.nickname }}</strong>
            <span class="stars">{{ '★'.repeat(rev.rating) }}</span>
          </div>
          <p class="review-text">{{ rev.content }}</p>
        </div>
      </div>
      <label class="field-label">评价商品
        <select v-model="reviewForm.productId">
          <option v-for="item in order.items" :key="item.productId" :value="item.productId">{{ item.productName }}</option>
        </select>
      </label>
      <label class="field-label">评分
        <select v-model.number="reviewForm.rating">
          <option :value="5">5 星 - 非常满意</option>
          <option :value="4">4 星 - 满意</option>
          <option :value="3">3 星 - 一般</option>
          <option :value="2">2 星 - 较差</option>
          <option :value="1">1 星 - 很不满意</option>
        </select>
      </label>
      <label class="field-label">评价内容
        <input id="reviewContentInput" v-model="reviewForm.content" placeholder="分享你的使用体验..." />
      </label>
      <button id="submitReviewBtn" class="primary-btn" style="margin-top: 10px;" :disabled="busy" @click="handleReview">发表评价</button>
    </section>
  </template>
  <div v-else class="empty"><b>没有找到这个订单</b></div>
</template>
