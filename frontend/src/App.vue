<script setup>
import { onMounted, onUnmounted } from 'vue';
import { RouterView, useRoute, useRouter } from 'vue-router';
import TabBar from './components/TabBar.vue';
import { useShop } from './composables/useShop.js';

const route = useRoute();
const router = useRouter();
const { state, isLoggedIn, isMerchant, toast, showToast, initialize, dispose } = useShop();

onMounted(initialize);
onUnmounted(dispose);
</script>

<template>
  <div class="app-shell">
    <header class="topbar">
      <div style="cursor: pointer;" @click="router.push('/')">
        <p class="eyebrow">SHIGUANG MARKET · 饷店</p>
        <h1>拾光好物</h1>
      </div>
      <div class="topbar-actions">
        <button
          v-if="isMerchant"
          class="workbench-btn"
          :class="{ active: route.name === 'admin' }"
          @click="router.push(route.name === 'admin' ? '/' : '/admin')"
        >{{ route.name === 'admin' ? '回商城' : '商家工作台' }}</button>
        <button
          v-if="isLoggedIn"
          class="round-button"
          :title="`${state.user.nickname}（个人设置）`"
          @click="router.push('/account')"
        >{{ state.user.avatar || '😺' }}</button>
        <button v-else id="topLoginBtn" class="workbench-btn" @click="router.push('/login')">登录</button>
        <button class="round-button" id="noticeButton" aria-label="消息提醒" @click="showToast('前后端分离架构：Vue 3 + Spring Boot + MySQL 8')">●</button>
      </div>
    </header>
    <main id="app" aria-live="polite"><RouterView /></main>
    <TabBar />
  </div>
  <div id="toast" class="toast" :class="{ show: toast.visible }" role="status" :aria-hidden="!toast.visible">{{ toast.message }}</div>
</template>
