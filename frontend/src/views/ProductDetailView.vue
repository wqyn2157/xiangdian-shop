<script setup>
import { computed, onMounted, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { getProductDetail, getReviews } from '../services/shopService.js';
import { useShop } from '../composables/useShop.js';
import { moneyFen } from '../utils/money.js';

const route = useRoute();
const router = useRouter();
const { isLoggedIn, favoriteIdSet, addToCart, toggleFavorite, showToast } = useShop();

const product = ref(null);
const reviews = ref([]);
const loading = ref(true);

const isFavorited = computed(() => product.value && favoriteIdSet.value.has(product.value.id));

async function load() {
  loading.value = true;
  try {
    const id = route.params.id;
    const [detail, reviewList] = await Promise.all([
      getProductDetail(id),
      getReviews({ productId: id })
    ]);
    product.value = detail;
    reviews.value = reviewList || [];
  } catch (error) {
    product.value = null;
    showToast(error.message || '商品加载失败');
  } finally {
    loading.value = false;
  }
}

async function handleAdd() {
  if (!isLoggedIn.value) {
    showToast('请先登录后再加入购物车');
    router.push(`/login?redirect=/product/${product.value.id}`);
    return;
  }
  await addToCart(product.value.id);
}

async function handleFav() {
  if (!isLoggedIn.value) {
    showToast('请先登录后再收藏商品');
    router.push(`/login?redirect=/product/${product.value.id}`);
    return;
  }
  await toggleFavorite(product.value.id);
}

onMounted(load);
watch(() => route.params.id, load);
</script>

<template>
  <button class="back-btn" @click="router.back()">‹ 返回</button>

  <div v-if="loading" class="empty">正在加载商品详情...</div>
  <template v-else-if="product">
    <section class="panel-card">
      <div class="detail-art" :style="{ '--art': product.artColor || '#f4efff' }">{{ product.emoji }}</div>
      <div class="panel-row" style="margin-top: 12px;">
        <span class="status-pill">{{ product.categoryName }}</span>
        <span class="sub-meta">库存 {{ product.stock }} 件 · 已售 {{ product.salesCount }} 件</span>
      </div>
      <h2 style="margin: 10px 0 6px;">{{ product.name }}</h2>
      <div>
        <strong class="price" style="font-size: 22px;">{{ moneyFen(product.priceFen) }}</strong>
        <span class="old-price" style="font-size: 13px;">{{ moneyFen(product.oldPriceFen) }}</span>
      </div>
      <p class="sub-meta" style="margin: 12px 0 14px; line-height: 1.6;">{{ product.description }}</p>
      <div class="action-stack">
        <button id="detailAddBtn" class="primary-btn" :disabled="product.stock <= 0 || product.status !== 'ON_SALE'" @click="handleAdd">
          {{ product.status !== 'ON_SALE' ? '商品已下架' : product.stock > 0 ? '加入购物车' : '暂时缺货' }}
        </button>
        <div class="two-col">
          <button id="favToggleBtn" class="secondary-btn" @click="handleFav">
            {{ isFavorited ? '♥ 已收藏' : '♡ 收藏商品' }}
          </button>
          <button class="secondary-btn" @click="router.push('/cart')">查看购物车</button>
        </div>
      </div>
    </section>

    <section class="panel-card">
      <h3>商品评价（{{ reviews.length }}）</h3>
      <div v-if="!reviews.length" class="sub-meta">暂无评价，确认收货后可发表首条评价</div>
      <div v-for="rev in reviews" :key="rev.id" class="review-item">
        <div class="panel-row">
          <strong>{{ rev.avatar }} {{ rev.nickname }}</strong>
          <span class="stars">{{ '★'.repeat(rev.rating) }}{{ '☆'.repeat(5 - rev.rating) }}</span>
        </div>
        <p class="review-text">{{ rev.content }}</p>
        <small class="sub-meta">{{ rev.createdAt }}</small>
      </div>
    </section>
  </template>
  <div v-else class="empty"><b>没有找到该商品</b>可能已下架或不存在</div>
</template>
