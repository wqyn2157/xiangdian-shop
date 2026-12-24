<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue';
import { useRouter } from 'vue-router';
import { createOrder, getCoupons, previewCheckout } from '../services/shopService.js';
import { useShop } from '../composables/useShop.js';
import { moneyFen } from '../utils/money.js';

const router = useRouter();
const { state, isLoggedIn, defaultAddress, refreshCart, refreshAddresses, refreshProfile, showToast } = useShop();

const shipping = reactive({
  recipient: defaultAddress.value?.recipient || '拾光会员',
  phone: defaultAddress.value?.phone || '13800000001',
  address: defaultAddress.value?.address || '河南省濮阳市华龙区拾光路 1 号'
});
const coupons = ref([]);
const selectedCouponId = ref(null);
const preview = ref(null);
const formError = ref('');
const submitting = ref(false);

const availableCoupons = computed(() =>
  coupons.value.filter(c => c.status === 'AVAILABLE')
);

function pickAddress(addr) {
  shipping.recipient = addr.recipient;
  shipping.phone = addr.phone;
  shipping.address = addr.address;
  showToast(`已选用「${addr.tag}」收货地址`);
}

async function loadPreview() {
  if (!state.cart.length) {
    preview.value = null;
    return;
  }
  try {
    preview.value = await previewCheckout({
      cartVersion: state.cartVersion,
      couponId: selectedCouponId.value || null
    });
    formError.value = '';
  } catch (error) {
    if (selectedCouponId.value) {
      selectedCouponId.value = null;
    }
    formError.value = error.message || '金额试算失败';
  }
}

async function submitOrder() {
  formError.value = '';
  if (!shipping.recipient.trim()) {
    formError.value = '请填写收件人姓名';
    return;
  }
  if (!/^1\d{10}$/.test(shipping.phone.trim())) {
    formError.value = '手机号须为以 1 开头的 11 位数字';
    return;
  }
  if (shipping.address.trim().length < 5) {
    formError.value = '详细地址至少填写 5 个字';
    return;
  }
  submitting.value = true;
  try {
    const idemKey = `web-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`;
    const order = await createOrder({
      cartVersion: state.cartVersion,
      expectedPayableFen: preview.value?.payableFen,
      couponId: selectedCouponId.value || null,
      shipping: {
        recipient: shipping.recipient.trim(),
        phone: shipping.phone.trim(),
        address: shipping.address.trim()
      }
    }, idemKey);
    await Promise.all([refreshCart(), refreshProfile()]);
    showToast('订单提交成功');
    router.replace(`/orders/${order.orderNo}`);
  } catch (error) {
    formError.value = error.message || '下单失败，请稍后重试';
    if (error.code === 'CART_VERSION_CONFLICT' || error.code === 'PRICE_CHANGED') {
      await refreshCart();
      await loadPreview();
    }
  } finally {
    submitting.value = false;
  }
}

onMounted(async () => {
  if (!isLoggedIn.value) {
    router.replace('/login?redirect=/checkout');
    return;
  }
  await Promise.allSettled([refreshCart(), refreshAddresses()]);
  if (defaultAddress.value) {
    shipping.recipient = defaultAddress.value.recipient;
    shipping.phone = defaultAddress.value.phone;
    shipping.address = defaultAddress.value.address;
  }
  coupons.value = (await getCoupons('AVAILABLE').catch(() => [])) || [];
  await loadPreview();
});

watch(selectedCouponId, loadPreview);
</script>

<template>
  <button class="back-btn" @click="router.push('/cart')">‹ 返回购物车</button>
  <h2 class="page-heading">确认订单</h2>

  <div v-if="!state.cart.length" class="empty">
    <b>购物车暂无待结算商品</b>
    <button class="secondary-btn" style="margin-top: 10px;" @click="router.push('/')">回首页逛逛</button>
  </div>

  <template v-else>
    <section class="panel-card">
      <div class="panel-row" style="margin-bottom: 6px;">
        <h3 style="margin: 0;">收货信息</h3>
        <button class="text-btn" @click="router.push('/addresses')">管理地址簿 ›</button>
      </div>
      <div v-if="state.addresses.length > 1" class="chip-row" style="margin-bottom: 8px;">
        <button v-for="addr in state.addresses" :key="addr.id" class="chip" @click="pickAddress(addr)">
          {{ addr.tag }} · {{ addr.recipient }}
        </button>
      </div>
      <label class="field-label">收件人
        <input id="recipientInput" v-model="shipping.recipient" placeholder="请输入收件人姓名" />
      </label>
      <label class="field-label">手机号
        <input id="phoneInput" v-model="shipping.phone" placeholder="请输入 11 位手机号" />
      </label>
      <label class="field-label">收货地址
        <input id="addressInput" v-model="shipping.address" placeholder="请输入省市区与门牌号（至少 5 字）" />
      </label>
    </section>

    <section class="panel-card">
      <h3>商品清单</h3>
      <div v-for="item in state.cart" :key="item.productId" class="order-line">
        <span>{{ item.emoji }} {{ item.productName }} × {{ item.quantity }}</span>
        <strong>{{ moneyFen(item.lineTotalFen) }}</strong>
      </div>
    </section>

    <section class="panel-card">
      <div class="panel-row" style="margin-bottom: 8px;">
        <h3 style="margin: 0;">优惠券</h3>
        <button class="text-btn" @click="router.push('/coupons')">去领更多券 ›</button>
      </div>
      <div v-if="availableCoupons.length" class="coupon-select">
        <button class="chip" :class="{ active: selectedCouponId === null }" @click="selectedCouponId = null">不使用优惠券</button>
        <button
          v-for="c in availableCoupons"
          :key="c.id"
          class="chip"
          :class="{ active: selectedCouponId === c.id }"
          :disabled="(preview?.subtotalFen ?? state.cartTotalFen) < c.minSpendFen"
          @click="selectedCouponId = c.id"
        >{{ c.title }}</button>
      </div>
      <p v-else class="sub-meta">暂无可用优惠券，可点击右上角免费领取</p>
    </section>

    <section class="panel-card" v-if="preview">
      <div class="order-line"><span>商品小计</span><span>{{ moneyFen(preview.subtotalFen) }}</span></div>
      <div class="order-line"><span>优惠减免</span><span>-{{ moneyFen(preview.discountFen) }}</span></div>
      <div class="order-line"><span>运费</span><span>{{ moneyFen(preview.shippingFen) }}</span></div>
      <div class="order-line" style="border-bottom: 0; font-size: 16px;">
        <strong>应付金额</strong>
        <strong class="price">{{ moneyFen(preview.payableFen) }}</strong>
      </div>
    </section>

    <div v-if="formError" class="error-box">{{ formError }}</div>

    <button id="submitOrderBtn" class="primary-btn" :disabled="submitting || !preview" @click="submitOrder">
      {{ submitting ? '正在提交订单...' : !preview ? '正在核算金额...' : `提交订单 · ${moneyFen(preview.payableFen)}` }}
    </button>
  </template>
</template>
