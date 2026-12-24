<script setup>
import { onMounted, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import {
  createAddress,
  deleteAddressApi,
  setDefaultAddressApi,
  updateAddress
} from '../services/shopService.js';
import { useShop } from '../composables/useShop.js';

const router = useRouter();
const { state, isLoggedIn, refreshAddresses, showToast } = useShop();

const editing = ref(false);
const saving = ref(false);
const form = reactive({
  id: null,
  recipient: '',
  phone: '',
  address: '',
  tag: '家',
  isDefault: true
});

function startNew() {
  editing.value = true;
  form.id = null;
  form.recipient = state.user?.nickname || '';
  form.phone = state.user?.phone || '';
  form.address = '';
  form.tag = '家';
  form.isDefault = !state.addresses.length;
}

function startEdit(addr) {
  editing.value = true;
  form.id = addr.id;
  form.recipient = addr.recipient;
  form.phone = addr.phone;
  form.address = addr.address;
  form.tag = addr.tag || '常用';
  form.isDefault = Boolean(addr.isDefault);
}

async function handleSave() {
  if (!form.recipient.trim()) {
    showToast('请填写收件人');
    return;
  }
  if (!/^1\d{10}$/.test(form.phone.trim())) {
    showToast('手机号须为以 1 开头的 11 位数字');
    return;
  }
  if (form.address.trim().length < 5) {
    showToast('详细地址至少填写 5 个字');
    return;
  }
  saving.value = true;
  try {
    const body = {
      recipient: form.recipient.trim(),
      phone: form.phone.trim(),
      address: form.address.trim(),
      tag: form.tag.trim() || '常用',
      isDefault: form.isDefault
    };
    if (form.id) {
      await updateAddress(form.id, body);
      showToast('地址已更新到数据库');
    } else {
      await createAddress(body);
      showToast('新地址已保存到数据库');
    }
    editing.value = false;
    await refreshAddresses();
  } catch (error) {
    showToast(error.message || '保存地址失败');
  } finally {
    saving.value = false;
  }
}

async function handleSetDefault(id) {
  try {
    await setDefaultAddressApi(id);
    await refreshAddresses();
    showToast('已设为默认地址');
  } catch (error) {
    showToast(error.message || '设置失败');
  }
}

async function handleDelete(id) {
  try {
    await deleteAddressApi(id);
    await refreshAddresses();
    showToast('地址已删除');
  } catch (error) {
    showToast(error.message || '删除失败');
  }
}

onMounted(() => {
  if (isLoggedIn.value) {
    refreshAddresses().catch(() => {});
  }
});
</script>

<template>
  <button class="back-btn" @click="router.push('/profile')">‹ 返回我的</button>
  <div class="panel-row" style="margin-bottom: 12px;">
    <h2 class="page-heading" style="margin: 0;">收货地址簿</h2>
    <button v-if="isLoggedIn" class="pill-btn" @click="startNew">+ 新增地址</button>
  </div>

  <div v-if="!isLoggedIn" class="empty">
    <b>请先登录后管理收货地址</b>
    <button class="primary-btn" style="margin-top: 12px;" @click="router.push('/login?redirect=/addresses')">去登录</button>
  </div>

  <template v-else>
    <section v-if="editing" class="panel-card">
      <h3>{{ form.id ? '编辑收货地址' : '新增收货地址' }}</h3>
      <label class="field-label">收件人
        <input v-model="form.recipient" placeholder="请输入收件人姓名" />
      </label>
      <label class="field-label">手机号
        <input v-model="form.phone" placeholder="11 位手机号" />
      </label>
      <label class="field-label">详细地址
        <input v-model="form.address" placeholder="省市区街道门牌号（至少 5 字）" />
      </label>
      <label class="field-label">标签
        <input v-model="form.tag" placeholder="家 / 公司 / 学校" />
      </label>
      <label class="checkbox-row">
        <input type="checkbox" v-model="form.isDefault" /> 设为默认收货地址
      </label>
      <div class="row-actions" style="margin-top: 12px;">
        <button class="primary-btn" :disabled="saving" @click="handleSave">{{ saving ? '保存中...' : '保存地址' }}</button>
        <button class="secondary-btn" @click="editing = false">取消</button>
      </div>
    </section>

    <div v-if="!state.addresses.length" class="empty"><b>还没有收货地址</b>点击右上角新增一个吧</div>
    <article v-for="addr in state.addresses" :key="addr.id" class="panel-card">
      <div class="panel-row">
        <div>
          <strong>{{ addr.recipient }}</strong> · {{ addr.phone }}
          <span class="status-pill" style="margin-left: 6px;">{{ addr.tag }}</span>
          <span v-if="addr.isDefault" class="status-pill accent-pill" style="margin-left: 4px;">默认</span>
        </div>
      </div>
      <p class="sub-meta" style="margin: 8px 0 10px;">{{ addr.address }}</p>
      <div class="panel-row">
        <button v-if="!addr.isDefault" class="text-btn" @click="handleSetDefault(addr.id)">设为默认</button>
        <span v-else class="sub-meta">下单时自动填入</span>
        <div class="row-actions">
          <button class="text-btn" @click="startEdit(addr)">编辑</button>
          <button class="text-btn danger-text" @click="handleDelete(addr.id)">删除</button>
        </div>
      </div>
    </article>
  </template>
</template>
