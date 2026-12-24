<script setup>
import { computed, onMounted, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { getOrders } from '../services/shopService.js';
import { useShop } from '../composables/useShop.js';
import { moneyFen } from '../utils/money.js';

const route = useRoute();
const router = useRouter();
const { isLoggedIn, showToast } = useShop();

const STATUS_LABELS = {
  ALL: '全部',
  PENDING_PAYMENT: '待付款',
  PAID: '待发货',
  SHIPPED: '待收货',
  COMPLETED: '已完成',
  REFUNDED: '已退款',
  CANCELLED: '已取消'
};

const tabs = ['ALL', 'PENDING_PAYMENT', 'PAID', 'SHIPPED', 'COMPLETED', 'REFUNDED', 'CANCELLED'];
const currentStatus = computed(() => route.query.status || 'ALL');
const orders = ref([]);
const loading = ref(true);

async function load() {
  if (!isLoggedIn.value) {
    loading.value = false;
    return;
  }
  loading.value = true;
  try {
    const queryStatus = currentStatus.value === 'ALL' ? '' : currentStatus.value;
    orders.value = await getOrders(queryStatus);
  } catch (error) {
    showToast(error.message || '订单加载失败');
  } finally {
    loading.value = false;
  }
}

function selectTab(status) {
  router.replace(status === 'ALL' ? '/orders' : `/orders?status=${status}`);
}

onMounted(load);
watch([currentStatus, isLoggedIn], load);
</script>

<template>
  <button class="back-btn" @click="router.push('/profile')">‹ 返回我的</button>
  <h2 class="page-heading">我的订单</h2>

  <div v-if="!isLoggedIn" class="empty">
    <b>请先登录后查看订单</b>
    <button class="primary-btn" style="margin-top: 12px;" @click="router.push('/login?redirect=/orders')">去登录</button>
  </div>

  <template v-else>
    <div class="chip-row" style="margin-bottom: 14px;">
      <button
        v-for="tab in tabs"
        :key="tab"
        class="chip"
        :class="{ active: currentStatus === tab }"
        @click="selectTab(tab)"
      >{{ STATUS_LABELS[tab] }}</button>
    </div>

    <div v-if="loading" class="empty">正在加载订单...</div>
    <div v-else-if="!orders.length" class="empty"><b>暂无相关订单</b>去首页逛逛好物吧</div>
    <article
      v-else
      v-for="order in orders"
      :key="order.orderNo"
      class="panel-card order-card"
      @click="router.push(`/orders/${order.orderNo}`)"
    >
      <div class="panel-row">
        <strong class="sub-meta">订单号 {{ order.orderNo }}</strong>
        <span class="status-pill" :class="{ danger: order.status === 'REFUNDED' || order.status === 'CANCELLED' }">
          {{ STATUS_LABELS[order.status] || order.status }}
        </span>
      </div>
      <div v-for="item in order.items" :key="item.id" class="order-line">
        <span>{{ item.emoji }} {{ item.productName }} × {{ item.quantity }}</span>
        <span>{{ moneyFen(item.lineTotalFen) }}</span>
      </div>
      <div class="panel-row" style="margin-top: 10px;">
        <small class="sub-meta">{{ order.createdAt }}</small>
        <strong class="price">实付 {{ moneyFen(order.payableFen) }}</strong>
      </div>
    </article>
  </template>
</template>
