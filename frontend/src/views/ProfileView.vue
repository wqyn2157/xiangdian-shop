<script setup>
import { computed, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { useShop } from '../composables/useShop.js';

const router = useRouter();
const { state, isLoggedIn, isMerchant, refreshProfile } = useShop();

const counts = computed(() => state.profile?.orderCounts || {});
const availableCoupons = computed(() => state.profile?.availableCoupons ?? 0);
const favoriteCount = computed(() => state.profile?.favoriteCount ?? state.favorites.length);
const addressCount = computed(() => state.profile?.addressCount ?? state.addresses.length);

onMounted(() => {
  if (isLoggedIn.value) {
    refreshProfile().catch(() => {});
  }
});
</script>

<template>
  <section v-if="isLoggedIn" class="profile-card" style="cursor: pointer;" @click="router.push('/account')">
    <div class="panel-row">
      <div style="display: flex; align-items: center; gap: 14px;">
        <div class="avatar" style="margin: 0;">{{ state.user.avatar }}</div>
        <div>
          <h2>{{ state.user.nickname }}</h2>
          <p>@{{ state.user.username }} · {{ isMerchant ? '商家账号' : `已完成 ${counts.COMPLETED ?? 0} 笔订单` }}</p>
        </div>
      </div>
      <span class="profile-switch">资料 / 退出 ›</span>
    </div>
  </section>
  <section v-else class="profile-card" style="cursor: pointer;" @click="router.push('/login?redirect=/profile')">
    <div class="panel-row">
      <div style="display: flex; align-items: center; gap: 14px;">
        <div class="avatar" style="margin: 0;">👤</div>
        <div>
          <h2>点击登录 / 注册</h2>
          <p>登录后同步购物车、收藏夹、地址簿与订单</p>
        </div>
      </div>
      <span class="profile-switch">去登录 ›</span>
    </div>
  </section>

  <section class="order-row">
    <button @click="router.push('/orders?status=PENDING_PAYMENT')">
      <span>◷</span>待付款 <em v-if="counts.PENDING_PAYMENT">{{ counts.PENDING_PAYMENT }}</em>
    </button>
    <button @click="router.push('/orders?status=PAID')">
      <span>□</span>待发货 <em v-if="counts.PAID">{{ counts.PAID }}</em>
    </button>
    <button @click="router.push('/orders?status=SHIPPED')">
      <span>▣</span>待收货 <em v-if="counts.SHIPPED">{{ counts.SHIPPED }}</em>
    </button>
    <button @click="router.push('/orders?status=COMPLETED')">
      <span>✓</span>已完成 <em v-if="counts.COMPLETED">{{ counts.COMPLETED }}</em>
    </button>
  </section>

  <div class="list">
    <button @click="router.push('/orders')">全部订单与售后 <small>{{ counts.ALL ?? 0 }} 笔 ›</small></button>
    <button @click="router.push('/favorites')">我的收藏夹 <small>{{ favoriteCount }} 件 ›</small></button>
    <button @click="router.push('/coupons')">领券中心与卡包 <small>{{ availableCoupons }} 张可用 ›</small></button>
    <button @click="router.push('/reviews')">我的评价管理 <small>查看与删除 ›</small></button>
    <button @click="router.push('/addresses')">收货地址簿 <small>{{ addressCount }} 个地址 ›</small></button>
    <button @click="router.push('/account')">账号资料与密码 <small>{{ isLoggedIn ? '修改资料 / 退出' : '未登录' }} ›</small></button>
    <button v-if="isMerchant" @click="router.push('/admin')">饷店商家工作台 <small>商品 / 发货 / 售后 / 发券 ›</small></button>
    <button v-else @click="router.push('/admin')">商家工作台入口 <small>需商家账号登录 ›</small></button>
  </div>
</template>
