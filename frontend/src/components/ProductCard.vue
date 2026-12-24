<script setup>
import { useRouter } from 'vue-router';
import { moneyFen } from '../utils/money.js';

const router = useRouter();
const props = defineProps({ product: { type: Object, required: true } });
defineEmits(['add']);

function openDetail() {
  router.push(`/product/${props.product.id}`);
}
</script>

<template>
  <article class="product-card" @click="openDetail">
    <div class="product-art" :style="{ '--art': product.artColor || '#f4efff' }">
      {{ product.emoji }}
      <span v-if="product.salesCount !== undefined" class="sales-tag">已售 {{ product.salesCount }}</span>
    </div>
    <div class="product-info">
      <h3>{{ product.name }}</h3>
      <span class="price">{{ moneyFen(product.priceFen) }}</span>
      <span class="old-price">{{ moneyFen(product.oldPriceFen) }}</span>
      <button class="add" :data-add="product.id" aria-label="加入购物车" @click.stop="$emit('add', product.id)">+</button>
    </div>
  </article>
</template>
