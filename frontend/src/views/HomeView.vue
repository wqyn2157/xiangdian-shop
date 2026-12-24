<script setup>
import { computed, ref } from 'vue';
import { useRouter } from 'vue-router';
import HeroCarousel from '../components/HeroCarousel.vue';
import ProductCard from '../components/ProductCard.vue';
import { useShop } from '../composables/useShop.js';

const router = useRouter();
const { state, isLoggedIn, addToCart, selectCategory, showToast } = useShop();
const keyword = ref('');
const searched = ref(false);
const sortBy = ref('default');

const shown = computed(() => {
  const base = searched.value
    ? state.products.filter(product => product.name.includes(keyword.value.trim()))
    : state.products.slice(0, 4);
  const copy = [...base];
  if (sortBy.value === 'sales_desc') copy.sort((a, b) => (b.salesCount || 0) - (a.salesCount || 0));
  if (sortBy.value === 'price_asc') copy.sort((a, b) => a.priceFen - b.priceFen);
  if (sortBy.value === 'price_desc') copy.sort((a, b) => b.priceFen - a.priceFen);
  return copy;
});

const availableCoupons = computed(() => state.profile?.availableCoupons ?? 0);

const links = [
  { category: '食品', label: '美食', icon: '♨' },
  { category: '居家', label: '居家', icon: '⌂' },
  { category: '服饰', label: '服饰', icon: '♧' },
  { category: '数码', label: '数码', icon: '◉' }
];

function openCategory(category) {
  selectCategory(category);
  router.push('/category');
}

async function handleAdd(productId) {
  if (!isLoggedIn.value) {
    showToast('请先登录后再加入购物车');
    router.push('/login?redirect=/');
    return;
  }
  await addToCart(productId);
}
</script>

<template>
  <section class="search">
    <span>⌕</span>
    <input id="searchInput" v-model="keyword" placeholder="搜索好物、品牌、关键词" @input="searched = true" />
  </section>
  <HeroCarousel />
  <div class="quick-links">
    <button v-for="link in links" :key="link.category" class="quick-link" :data-filter="link.category" @click="openCategory(link.category)">
      <span>{{ link.icon }}</span>{{ link.label }}
    </button>
  </div>

  <section class="promo-strip" @click="router.push('/coupons')">
    <div>
      <strong>🎁 领券中心 · 限时满减</strong>
      <p>{{ isLoggedIn ? `当前可用 ${availableCoupons} 张券，还可免费再领` : '登录即可免费领取满减与无门槛优惠券' }}</p>
    </div>
    <span class="pill-btn">去领券 ›</span>
  </section>

  <div class="section-head">
    <h2>{{ searched ? '搜索结果' : '人气推荐' }}</h2>
    <button data-page="category" @click="router.push('/category')">查看全部 ›</button>
  </div>

  <div v-if="searched" class="sort-bar" style="margin-bottom: 12px;">
    <button class="sort-btn" :class="{ active: sortBy === 'default' }" @click="sortBy = 'default'">综合</button>
    <button class="sort-btn" :class="{ active: sortBy === 'sales_desc' }" @click="sortBy = 'sales_desc'">销量优先</button>
    <button class="sort-btn" :class="{ active: sortBy === 'price_asc' }" @click="sortBy = 'price_asc'">价格 ↑</button>
    <button class="sort-btn" :class="{ active: sortBy === 'price_desc' }" @click="sortBy = 'price_desc'">价格 ↓</button>
  </div>

  <section class="product-grid" id="productGrid">
    <ProductCard v-for="product in shown" :key="product.id" :product="product" @add="handleAdd" />
    <div v-if="searched && !shown.length" class="empty"><b>没有找到商品</b>换个关键词试试</div>
  </section>
</template>
