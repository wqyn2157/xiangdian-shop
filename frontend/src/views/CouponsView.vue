<script setup>
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { createCoupon, deleteCoupon } from '../services/shopService.js';
import { useShop } from '../composables/useShop.js';
import { moneyFen } from '../utils/money.js';

const router = useRouter();
const { state, isLoggedIn, refreshProfile, showToast } = useShop();

const filter = ref('ALL');
const claiming = ref('');

const templates = [
  { key: 'NEW6', title: '每日惊喜满 39 减 6 元券', discountFen: 600, minSpendFen: 3900, desc: '全品类通用 · 立即生效' },
  { key: 'BIG25', title: '品质生活满 129 减 25 元券', discountFen: 2500, minSpendFen: 12900, desc: '大额满减 · 精选好物专享' },
  { key: 'FREE5', title: '限时无门槛 5 元现金券', discountFen: 500, minSpendFen: 0, desc: '任意金额可用 · 限量放送' }
];

const shownCoupons = computed(() => {
  if (filter.value === 'ALL') return state.coupons;
  return state.coupons.filter(c => c.status === filter.value);
});

async function handleClaim(tpl) {
  if (!isLoggedIn.value) {
    showToast('请先登录后领券');
    router.push('/login?redirect=/coupons');
    return;
  }
  claiming.value = tpl.key;
  try {
    const code = `SG-${tpl.key}-${Date.now().toString().slice(-5)}`;
    await createCoupon({
      userId: state.user.id,
      code,
      title: tpl.title,
      discountFen: tpl.discountFen,
      minSpendFen: tpl.minSpendFen
    });
    await refreshProfile();
    showToast(`已领取：${tpl.title}`);
  } catch (error) {
    showToast(error.message || '领取失败');
  } finally {
    claiming.value = '';
  }
}

async function handleDelete(coupon) {
  try {
    await deleteCoupon(coupon.id);
    await refreshProfile();
    showToast('优惠券已删除');
  } catch (error) {
    showToast(error.message || '删除失败');
  }
}

onMounted(() => {
  if (isLoggedIn.value) {
    refreshProfile().catch(() => {});
  }
});
</script>

<template>
  <button class="back-btn" @click="router.push('/profile')">‹ 返回我的</button>
  <h2 class="page-heading">领券中心与卡包</h2>

  <section class="panel-card">
    <h3>热门活动领券</h3>
    <div v-for="tpl in templates" :key="tpl.key" class="coupon-ticket">
      <div class="ticket-left">
        <strong>{{ moneyFen(tpl.discountFen) }}</strong>
        <small>{{ tpl.minSpendFen > 0 ? `满 ${moneyFen(tpl.minSpendFen)} 可用` : '无门槛' }}</small>
      </div>
      <div class="ticket-mid">
        <h4>{{ tpl.title }}</h4>
        <p class="sub-meta">{{ tpl.desc }}</p>
      </div>
      <button class="pill-btn" :disabled="claiming === tpl.key" @click="handleClaim(tpl)">
        {{ claiming === tpl.key ? '领取中' : '领取' }}
      </button>
    </div>
  </section>

  <template v-if="isLoggedIn">
    <div class="section-head">
      <h2>我的卡包</h2>
      <button>共 {{ shownCoupons.length }} 张</button>
    </div>

    <div class="chip-row" style="margin-bottom: 12px;">
      <button class="chip" :class="{ active: filter === 'ALL' }" @click="filter = 'ALL'">全部</button>
      <button class="chip" :class="{ active: filter === 'AVAILABLE' }" @click="filter = 'AVAILABLE'">可用</button>
      <button class="chip" :class="{ active: filter === 'USED' }" @click="filter = 'USED'">已使用</button>
      <button class="chip" :class="{ active: filter === 'EXPIRED' }" @click="filter = 'EXPIRED'">已过期</button>
    </div>

    <div v-if="!shownCoupons.length" class="empty"><b>暂无该状态优惠券</b>快去上方领一张吧</div>
    <section v-else class="panel-card">
      <div v-for="coupon in shownCoupons" :key="coupon.id" class="coupon-row" :class="{ muted: coupon.status !== 'AVAILABLE' }">
        <div>
          <strong>{{ coupon.title }}</strong>
          <p class="sub-meta">满 {{ moneyFen(coupon.minSpendFen) }} 减 {{ moneyFen(coupon.discountFen) }} · 券码 {{ coupon.code }}</p>
        </div>
        <div class="row-actions">
          <button v-if="coupon.status === 'AVAILABLE'" class="pill-btn" @click="router.push('/cart')">去使用</button>
          <span v-else class="status-pill">{{ coupon.status === 'USED' ? '已用' : '过期' }}</span>
          <button v-if="coupon.status !== 'USED'" class="text-btn danger-text" @click="handleDelete(coupon)">删除</button>
        </div>
      </div>
    </section>
  </template>
  <div v-else class="empty">
    <b>登录后查看我的卡包</b>
    <button class="primary-btn" style="margin-top: 12px;" @click="router.push('/login?redirect=/coupons')">去登录</button>
  </div>
</template>
