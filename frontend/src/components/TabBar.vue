<script setup>
import { useRoute, useRouter } from 'vue-router';
import { useShop } from '../composables/useShop.js';

const route = useRoute();
const router = useRouter();
const { cartCount } = useShop();
const tabs = [
  { name: 'home', label: '首页', icon: '⌂' },
  { name: 'category', label: '分类', icon: '▦' },
  { name: 'cart', label: '购物车', icon: '□' },
  { name: 'profile', label: '我的', icon: '◌' }
];
</script>

<template>
  <nav class="tabbar" aria-label="主导航">
    <button v-for="tab in tabs" :key="tab.name" class="tab" :class="{ active: route.name === tab.name }" :data-page="tab.name" @click="router.push({ name: tab.name })"><span>{{ tab.icon }}</span>{{ tab.label }}<b v-if="tab.name === 'cart'" id="cartBadge">{{ cartCount }}</b></button>
  </nav>
</template>
