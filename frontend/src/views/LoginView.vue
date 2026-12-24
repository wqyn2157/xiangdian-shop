<script setup>
import { reactive, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useShop } from '../composables/useShop.js';

const route = useRoute();
const router = useRouter();
const { login, register } = useShop();

const mode = ref('login');
const submitting = ref(false);
const errorMsg = ref('');

const loginForm = reactive({ account: '', password: '' });
const regForm = reactive({ username: '', nickname: '', phone: '', password: '', avatar: '😺' });
const avatars = ['😺', '🦊', '🐼', '🐰', '🐻', '🐨'];

function fillDemo(account) {
  mode.value = 'login';
  loginForm.account = account;
  loginForm.password = '123456';
  errorMsg.value = '';
}

async function handleLogin() {
  errorMsg.value = '';
  if (!loginForm.account.trim() || !loginForm.password) {
    errorMsg.value = '请输入用户名/手机号和密码';
    return;
  }
  submitting.value = true;
  try {
    const user = await login(loginForm.account.trim(), loginForm.password);
    const redirect = typeof route.query.redirect === 'string' && route.query.redirect
      ? route.query.redirect
      : (['MERCHANT', 'ADMIN'].includes(user.role) ? '/admin' : '/');
    router.replace(redirect);
  } catch (error) {
    errorMsg.value = error.message || '登录失败，请检查账号密码';
  } finally {
    submitting.value = false;
  }
}

async function handleRegister() {
  errorMsg.value = '';
  if (regForm.username.trim().length < 2) {
    errorMsg.value = '用户名至少 2 个字符';
    return;
  }
  if (regForm.password.length < 6) {
    errorMsg.value = '密码长度至少 6 位';
    return;
  }
  if (!regForm.nickname.trim()) {
    errorMsg.value = '请填写昵称';
    return;
  }
  if (!/^1\d{10}$/.test(regForm.phone.trim())) {
    errorMsg.value = '手机号须为以 1 开头的 11 位数字';
    return;
  }
  submitting.value = true;
  try {
    await register({
      username: regForm.username.trim(),
      password: regForm.password,
      nickname: regForm.nickname.trim(),
      phone: regForm.phone.trim(),
      avatar: regForm.avatar
    });
    router.replace('/');
  } catch (error) {
    errorMsg.value = error.message || '注册失败';
  } finally {
    submitting.value = false;
  }
}
</script>

<template>
  <button class="back-btn" @click="router.push('/')">‹ 返回首页</button>

  <section class="panel-card" style="padding: 20px;">
    <div class="auth-tabs">
      <button :class="{ active: mode === 'login' }" @click="mode = 'login'; errorMsg = ''">密码登录</button>
      <button :class="{ active: mode === 'register' }" @click="mode = 'register'; errorMsg = ''">注册新账号</button>
    </div>

    <div v-if="errorMsg" class="error-box" style="margin-top: 12px;">{{ errorMsg }}</div>

    <form v-if="mode === 'login'" @submit.prevent="handleLogin">
      <label class="field-label">用户名或手机号
        <input id="loginAccountInput" v-model="loginForm.account" placeholder="如 shiguang_demo 或 13800000001" autocomplete="username" />
      </label>
      <label class="field-label">登录密码
        <input id="loginPasswordInput" type="password" v-model="loginForm.password" placeholder="请输入登录密码" autocomplete="current-password" />
      </label>
      <button id="loginSubmitBtn" type="submit" class="primary-btn" style="margin-top: 14px;" :disabled="submitting">
        {{ submitting ? '登录中...' : '立即登录' }}
      </button>
    </form>

    <form v-else @submit.prevent="handleRegister">
      <div class="avatar-picker">
        <button
          v-for="av in avatars"
          :key="av"
          type="button"
          class="avatar-opt"
          :class="{ active: regForm.avatar === av }"
          @click="regForm.avatar = av"
        >{{ av }}</button>
      </div>
      <label class="field-label">登录用户名（2-40 字符）
        <input v-model="regForm.username" placeholder="如 xiaoming_2026" />
      </label>
      <label class="field-label">昵称
        <input v-model="regForm.nickname" placeholder="如 小明同学" />
      </label>
      <label class="field-label">手机号
        <input v-model="regForm.phone" placeholder="11 位手机号" />
      </label>
      <label class="field-label">登录密码（至少 6 位）
        <input type="password" v-model="regForm.password" placeholder="请设置登录密码" />
      </label>
      <button type="submit" class="primary-btn" style="margin-top: 14px;" :disabled="submitting">
        {{ submitting ? '注册中...' : '完成注册并登录' }}
      </button>
    </form>
  </section>

  <section class="panel-card">
    <h3>演示测试账号（密码均为 123456）</h3>
    <p class="sub-meta">点击下方按钮自动填入账号密码，体验不同角色的权限隔离：</p>
    <div class="action-stack" style="margin-top: 10px;">
      <button id="demoBuyerBtn" class="secondary-btn" @click="fillDemo('shiguang_demo')">😺 填入买家账号：shiguang_demo（拾光会员）</button>
      <button id="demoBuyer2Btn" class="secondary-btn" @click="fillDemo('lin_buyer')">🦊 填入买家账号：lin_buyer（林小满）</button>
      <button id="demoMerchantBtn" class="secondary-btn" @click="fillDemo('merchant_chen')">🏪 填入商家账号：merchant_chen（拾光严选店主）</button>
    </div>
  </section>
</template>
