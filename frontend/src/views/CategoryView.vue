<script setup>
import { computed, onMounted, ref, watch } from 'vue';
import { useRouter } from 'vue-router';
import ProductCard from '../components/ProductCard.vue';
import { getProducts } from '../services/shopService.js';
import { useShop } from '../composables/useShop.js';

const router = useRouter();
const { state, isLoggedIn, addToCart, selectCategory, showToast } = useShop();

const keyword = ref('');
const sortBy = ref('default');
const shown = ref([]);
const loading = ref(false);

const sortOptions = [
  { key: 'default', label: '综合' },
  { key: 'sales_desc', label: '销量优先' },
  { key: 'price_asc', label: '价格 ↑' },
  { key: 'price_desc', label: '价格 ↓' }
];

const categories = computed(() => {
  const names = state.categories.map(item => item.name);
  return ['全部', ...(names.length ? names : ['家居', '食品', '居家', '服饰', '数码'])];
});

async function fetchList() {
  loading.value = true;
  try {
    shown.value = await getProducts({
      q: keyword.value.trim(),
      category: state.category === '全部' ? '' : state.category,
      sort: sortBy.value === 'default' ? '' : sortBy.value
    });
  } catch (error) {
    showToast(error.message || '加载商品失败');
  } finally {
    loading.value = false;
  }
}

async function handleAdd(productId) {
  if (!isLoggedIn.value) {
    showToast('请先登录后再加入购物车');
    router.push('/login?redirect=/category');
    return;
  }
  await addToCart(productId);
}

onMounted(fetchList);
watch([() => state.category, sortBy, keyword], fetchList);
</script>

<template>
  <section class="search">
    <span>⌕</span>
    <input id="categorySearchInput" v-model="keyword" placeholder="搜索分类下的商品..." />
  </section>

  <div class="sort-bar">
    <button
      v-for="opt in sortOptions"
      :key="opt.key"
      class="sort-btn"
      :class="{ active: sortBy === opt.key }"
      :data-sort="opt.key"
      @click="sortBy = opt.key"
    >{{ opt.label }}</button>
  </div>

  <div class="section-head" style="margin-top: 12px;">
    <h2>商品分类</h2>
    <button>共 {{ shown.length }} 件</button>
  </div>
  <section class="category-layout">
    <aside class="category-menu">
      <button
        v-for="category in categories"
        :key="category"
        :class="{ active: category === state.category }"
        :data-category="category"
        @click="selectCategory(category)"
      >{{ category }}</button>
    </aside>
    <div class="category-panel">
      <h2>{{ state.category }}</h2>
      <div v-if="loading" class="empty" style="padding: 28px 10px;">正在筛选...</div>
      <div v-else-if="shown.length" class="product-grid">
        <ProductCard v-for="product in shown" :key="product.id" :product="product" @add="handleAdd" />
      </div>
      <div v-else class="empty"><b>该分类暂无匹配商品</b>试试切换分类或清空搜索词</div>
    </div>
  </section>
</template>
