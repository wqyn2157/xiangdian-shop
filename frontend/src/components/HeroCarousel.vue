<script setup>
import { computed, onMounted, onUnmounted } from 'vue';
import { useRouter } from 'vue-router';
import { slides } from '../data/catalog.js';
import { useShop } from '../composables/useShop.js';

const router = useRouter();
const { state, selectSlide } = useShop();
const slide = computed(() => slides[state.slide]);
let timer;
function stop() { clearInterval(timer); }
function start() {
  stop();
  timer = setInterval(() => selectSlide((state.slide + 1) % slides.length), 3800);
}
function handleAction() {
  if (state.slide === 1) {
    router.push('/coupons');
  } else {
    router.push('/category');
  }
}
onMounted(start);
onUnmounted(stop);
</script>

<template>
  <section class="hero carousel" id="heroCarousel" :data-tone="slide.tone" @mouseenter="stop" @mouseleave="start">
    <p data-hero-eyebrow>{{ slide.eyebrow }}</p>
    <h2 data-hero-title>{{ slide.title }}</h2>
    <button data-hero-button data-page="category" @click="handleAction">{{ slide.button }}</button>
    <div class="carousel-dots" aria-label="活动轮播切换">
      <button v-for="(_, index) in slides" :key="index" :class="{ active: index === state.slide }" :data-slide="index" :aria-label="`切换到第 ${index + 1} 张活动图`" @click="selectSlide(index)"></button>
    </div>
  </section>
</template>
