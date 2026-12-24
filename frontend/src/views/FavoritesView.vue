<script setup>
import { onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { useShop } from '../composables/useShop.js';
import { moneyFen } from '../utils/money.js';

const router = useRouter();
const { state, isLoggedIn, refreshFavorites, addToCart, toggleFavorite } = useShop();

onMounted(() => {
  if (isLoggedIn.value) {
    refreshFavorites().catch(() => {});
  }
});
</script>

<template>
  <button class="back-btn" @click="router.push('/profile')">‹ 返回我的</button>
  <div class="panel-row" style="margin-bottom: 12px;">
    <h2 class="page-heading" style="margin: 0;">我的收藏</h2>
    <span class="sub-meta">共 {{ state.favorites.length }} 件</span>
  </div>

  <div v-if="!isLoggedIn" class="empty">
    <b>请先登录后查看收藏夹</b>
    <button class="primary-btn" style="margin-top: 12px;" @click="router.push('/login?redirect=/favorites')">去登录</button>
  </div>
  <div v-else-if="!state.favorites.length" class="empty">
    <b>还没有收藏任何商品</b>
    在商品详情页点击“收藏”即可保存到 MySQL
  </div>
  <article v-else v-for="item in state.favorites" :key="item.id" class="panel-card">
    <div class="panel-row" style="cursor: pointer;" @click="router.push(`/product/${item.id}`)">
      <div style="display: flex; align-items: center; gap: 12px; min-width: 0;">
        <span class="mini-art" :style="{ '--art': item.artColor || '#f4efff' }">{{ item.emoji }}</span>
        <div style="min-width: 0;">
          <strong>{{ item.name }}</strong>
          <p class="sub-meta">{{ item.categoryName }} · 销量 {{ item.salesCount }} · 库存 {{ item.stock }}</p>
          <strong class="price">{{ moneyFen(item.priceFen) }}</strong>
        </div>
      </div>
    </div>
    <div class="row-actions" style="margin-top: 10px; justify-content: flex-end;">
      <button class="text-btn danger-text" @click="toggleFavorite(item.id)">取消收藏</button>
      <button class="pill-btn" :disabled="item.stock <= 0 || item.status !== 'ON_SALE'" @click="addToCart(item.id)">加入购物车</button>
    </div>
  </article>
</template>
