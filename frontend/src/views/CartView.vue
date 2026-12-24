<script setup>
import { onMounted } from 'vue';
import { useRouter } from 'vue-router';
import ProductCard from '../components/ProductCard.vue';
import { useShop } from '../composables/useShop.js';
import { moneyFen } from '../utils/money.js';

const router = useRouter();
const { state, isLoggedIn, cartCount, cartTotalFen, refreshCart, addToCart, changeQuantity, removeFromCart } = useShop();

onMounted(() => {
  if (isLoggedIn.value) {
    refreshCart().catch(() => {});
  }
});
</script>

<template>
  <template v-if="!isLoggedIn">
    <div class="empty">
      <b>请先登录查看购物车</b>
      登录后购物车与订单会自动同步到 MySQL 数据库
      <button class="primary-btn" style="margin-top: 14px;" @click="router.push('/login?redirect=/cart')">去登录 / 注册</button>
    </div>
  </template>
  <template v-else-if="state.cart.length">
    <div class="section-head">
      <h2>我的购物车</h2>
      <button>共 {{ cartCount }} 件</button>
    </div>
    <article v-for="item in state.cart" :key="item.productId" class="cart-item">
      <div class="cart-art" :style="{ '--art': item.artColor || '#f4efff' }" @click="router.push(`/product/${item.productId}`)">{{ item.emoji }}</div>
      <div>
        <h3 @click="router.push(`/product/${item.productId}`)">{{ item.productName }}</h3>
        <strong class="price">{{ moneyFen(item.unitPriceFen) }}</strong>
        <div class="qty">
          <button :data-qty="item.productId" data-delta="-1" @click="changeQuantity(item.productId, -1)">−</button>
          <span>{{ item.quantity }}</span>
          <button :data-qty="item.productId" data-delta="1" @click="changeQuantity(item.productId, 1)">+</button>
        </div>
      </div>
      <button class="remove" :data-remove="item.productId" aria-label="删除商品" @click="removeFromCart(item.productId)">×</button>
    </article>
    <div class="checkout">
      <div>
        <small>合计</small><br />
        <strong>{{ moneyFen(cartTotalFen) }}</strong>
      </div>
      <button id="checkout" @click="router.push('/checkout')">去结算</button>
    </div>
  </template>
  <template v-else>
    <div class="empty"><b>购物车还是空的</b>去挑几件喜欢的好物吧</div>
    <section class="product-grid">
      <ProductCard v-for="product in state.products.slice(0, 2)" :key="product.id" :product="product" @add="addToCart" />
    </section>
  </template>
</template>
