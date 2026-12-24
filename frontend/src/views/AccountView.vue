<script setup>
import { onMounted, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import { updateSelfProfile } from '../services/shopService.js';
import { useShop } from '../composables/useShop.js';

const router = useRouter();
const { state, isLoggedIn, refreshProfile, logout, showToast } = useShop();

const saving = ref(false);
const avatars = ['😺', '🦊', '🐼', '🐰', '🐻', '🐨', '🦁', '🏪'];

const form = reactive({
  nickname: '',
  phone: '',
  avatar: '😺',
  newPassword: ''
});

function syncForm() {
  if (state.user) {
    form.nickname = state.user.nickname || '';
    form.phone = state.user.phone || '';
    form.avatar = state.user.avatar || '😺';
    form.newPassword = '';
  }
}

async function handleSave() {
  if (!form.nickname.trim()) {
    showToast('昵称不能为空');
    return;
  }
  if (!/^1\d{10}$/.test(form.phone.trim())) {
    showToast('手机号须为以 1 开头的 11 位数字');
    return;
  }
  if (form.newPassword && form.newPassword.length < 6) {
    showToast('新密码长度至少 6 位');
    return;
  }
  saving.value = true;
  try {
    const payload = {
      nickname: form.nickname.trim(),
      phone: form.phone.trim(),
      avatar: form.avatar
    };
    if (form.newPassword.trim()) {
      payload.newPassword = form.newPassword.trim();
    }
    await updateSelfProfile(payload);
    await refreshProfile();
    syncForm();
    showToast('个人资料已更新');
  } catch (error) {
    showToast(error.message || '保存失败');
  } finally {
    saving.value = false;
  }
}

function handleLogout() {
  logout();
  router.replace('/login');
}

onMounted(async () => {
  if (isLoggedIn.value) {
    await refreshProfile().catch(() => {});
    syncForm();
  }
});
</script>

<template>
  <button class="back-btn" @click="router.push('/profile')">‹ 返回我的</button>
  <h2 class="page-heading">个人资料与账号安全</h2>

  <div v-if="!isLoggedIn" class="empty">
    <b>当前未登录</b>
    <button class="primary-btn" style="margin-top: 12px;" @click="router.push('/login?redirect=/account')">去登录</button>
  </div>

  <template v-else>
    <section class="panel-card">
      <div class="panel-row">
        <h3>基本信息</h3>
        <span class="status-pill">{{ state.user.role === 'MERCHANT' ? '商家账号' : state.user.role === 'ADMIN' ? '管理员' : '买家会员' }}</span>
      </div>
      <p class="sub-meta">登录用户名：@{{ state.user.username }} · UID #{{ state.user.id }}</p>
      <div class="avatar-picker">
        <button
          v-for="av in avatars"
          :key="av"
          class="avatar-opt"
          :class="{ active: form.avatar === av }"
          @click="form.avatar = av"
        >{{ av }}</button>
      </div>
      <label class="field-label">会员昵称
        <input v-model="form.nickname" placeholder="请输入昵称" />
      </label>
      <label class="field-label">绑定手机号
        <input v-model="form.phone" placeholder="11 位手机号" />
      </label>
      <label class="field-label">修改登录密码（留空则不修改）
        <input type="password" v-model="form.newPassword" placeholder="输入 6 位以上新密码" />
      </label>
      <button class="primary-btn" style="margin-top: 12px;" :disabled="saving" @click="handleSave">
        {{ saving ? '保存中...' : '保存个人资料' }}
      </button>
    </section>

    <section class="panel-card">
      <div class="action-stack">
        <button class="secondary-btn" @click="router.push('/login')">切换其他账号登录</button>
        <button class="secondary-btn danger-text" @click="handleLogout">退出当前登录</button>
      </div>
    </section>
  </template>
</template>
