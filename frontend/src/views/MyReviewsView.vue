<script setup>
import { onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { deleteReview, getReviews } from '../services/shopService.js';
import { useShop } from '../composables/useShop.js';

const router = useRouter();
const { state, isLoggedIn, showToast } = useShop();

const reviews = ref([]);
const loading = ref(true);

function productName(productId) {
  return state.products.find(p => p.id === productId)?.name || `商品 #${productId}`;
}

async function load() {
  if (!isLoggedIn.value) {
    loading.value = false;
    return;
  }
  loading.value = true;
  try {
    reviews.value = (await getReviews({ userId: state.user.id })) || [];
  } catch (error) {
    showToast(error.message || '评价加载失败');
  } finally {
    loading.value = false;
  }
}

async function handleDelete(id) {
  try {
    await deleteReview(id);
    showToast('评价已删除');
    await load();
  } catch (error) {
    showToast(error.message || '删除评价失败');
  }
}

onMounted(load);
</script>

<template>
  <button class="back-btn" @click="router.push('/profile')">‹ 返回我的</button>
  <h2 class="page-heading">我的评价</h2>

  <div v-if="!isLoggedIn" class="empty">
    <b>请先登录后查看我的评价</b>
    <button class="primary-btn" style="margin-top: 12px;" @click="router.push('/login?redirect=/reviews')">去登录</button>
  </div>
  <div v-else-if="loading" class="empty">正在加载评价记录...</div>
  <div v-else-if="!reviews.length" class="empty">
    <b>还没有发表过评价</b>
    去已完成订单中写下第一条商品评价吧
  </div>
  <article v-else v-for="rev in reviews" :key="rev.id" class="panel-card">
    <div class="panel-row">
      <strong class="link-title" @click="router.push(`/product/${rev.productId}`)">{{ productName(rev.productId) }} ›</strong>
      <span class="stars">{{ '★'.repeat(rev.rating) }}{{ '☆'.repeat(5 - rev.rating) }}</span>
    </div>
    <p class="review-text" style="margin: 10px 0;">{{ rev.content }}</p>
    <div class="panel-row">
      <small class="sub-meta">{{ rev.createdAt }}</small>
      <button class="text-btn danger-text" @click="handleDelete(rev.id)">删除评价</button>
    </div>
  </article>
</template>
