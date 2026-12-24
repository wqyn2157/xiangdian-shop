<script setup>
import { onMounted, reactive, ref, watch } from 'vue';
import { useRouter } from 'vue-router';
import {
  createCategory,
  createCoupon,
  createProduct,
  decideRefund,
  deleteCategory,
  deleteProduct,
  getAdminCoupons,
  getAdminOrders,
  getAdminOverview,
  getAdminRefunds,
  getAllProducts,
  getCategories,
  getUsers,
  registerShipment,
  updateProduct,
  updateProductStatus,
  updateUserStatus
} from '../services/shopService.js';
import { useShop } from '../composables/useShop.js';
import { moneyFen } from '../utils/money.js';

const router = useRouter();
const { isLoggedIn, isMerchant, refreshCategories, refreshProducts, showToast } = useShop();

const tab = ref('products');
const overview = ref(null);
const products = ref([]);
const categories = ref([]);
const users = ref([]);
const orders = ref([]);
const refunds = ref([]);
const coupons = ref([]);

const orderFilter = ref('ALL');
const refundFilter = ref('PENDING');

const showProdForm = ref(false);
const editingProductId = ref(null);
const prodForm = reactive({
  categoryId: 1,
  name: '',
  description: '',
  priceYuan: 49.9,
  oldPriceYuan: 69.9,
  emoji: '🎁',
  artColor: '#f4efff',
  stock: 20,
  status: 'ON_SALE'
});

const catForm = reactive({ name: '', icon: '✦', sortOrder: 6 });
const couponForm = reactive({
  userId: 1,
  title: '商家专属满 60 减 12 元券',
  discountYuan: 12,
  minSpendYuan: 60
});
const shipInputs = reactive({});
const refundRemarks = reactive({});

const STATUS_LABEL = {
  PENDING_PAYMENT: '待付款',
  PAID: '待发货',
  SHIPPED: '已发货',
  COMPLETED: '已完成',
  REFUNDED: '已退款',
  CANCELLED: '已取消'
};

const REFUND_LABEL = {
  PENDING: '待审核',
  APPROVED: '已同意',
  REJECTED: '已拒绝'
};

async function loadOverview() {
  overview.value = await getAdminOverview();
}

async function loadProductsAndCategories() {
  const [prods, cats] = await Promise.all([getAllProducts(), getCategories()]);
  products.value = prods || [];
  categories.value = cats || [];
  if (categories.value.length && !prodForm.categoryId) {
    prodForm.categoryId = categories.value[0].id;
  }
}

async function loadOrders() {
  const query = orderFilter.value === 'ALL' ? '' : orderFilter.value;
  orders.value = (await getAdminOrders(query)) || [];
  for (const o of orders.value) {
    if (o.status === 'PAID' && !shipInputs[o.orderNo]) {
      shipInputs[o.orderNo] = {
        carrier: '顺丰速运',
        trackingNo: `SF${Date.now().toString().slice(-8)}${o.id}`
      };
    }
  }
}

async function loadRefunds() {
  const query = refundFilter.value === 'ALL' ? '' : refundFilter.value;
  refunds.value = (await getAdminRefunds(query)) || [];
  for (const r of refunds.value) {
    if (r.status === 'PENDING' && refundRemarks[r.refundNo] === undefined) {
      refundRemarks[r.refundNo] = '';
    }
  }
}

async function loadCoupons() {
  coupons.value = (await getAdminCoupons()) || [];
}

async function loadUsers() {
  users.value = (await getUsers()) || [];
  const firstCustomer = users.value.find(u => u.role === 'CUSTOMER' && u.status === 'ACTIVE');
  if (firstCustomer && !couponForm.userId) {
    couponForm.userId = firstCustomer.id;
  }
}

async function loadAll() {
  if (!isMerchant.value) return;
  await Promise.allSettled([
    loadOverview(),
    loadProductsAndCategories(),
    loadOrders(),
    loadRefunds(),
    loadCoupons(),
    loadUsers()
  ]);
}

function openCreateProduct() {
  editingProductId.value = null;
  prodForm.categoryId = categories.value[0]?.id || 1;
  prodForm.name = '';
  prodForm.description = '';
  prodForm.priceYuan = 49.9;
  prodForm.oldPriceYuan = 69.9;
  prodForm.emoji = '🎁';
  prodForm.artColor = '#f4efff';
  prodForm.stock = 20;
  prodForm.status = 'ON_SALE';
  showProdForm.value = true;
}

function openEditProduct(p) {
  editingProductId.value = p.id;
  prodForm.categoryId = p.categoryId;
  prodForm.name = p.name;
  prodForm.description = p.description || '';
  prodForm.priceYuan = Number((p.priceFen / 100).toFixed(2));
  prodForm.oldPriceYuan = Number((p.oldPriceFen / 100).toFixed(2));
  prodForm.emoji = p.emoji || '🎁';
  prodForm.artColor = p.artColor || '#f4efff';
  prodForm.stock = p.stock;
  prodForm.status = p.status;
  showProdForm.value = true;
}

async function saveProduct() {
  if (!prodForm.name.trim()) {
    showToast('请填写商品名称');
    return;
  }
  const priceFen = Math.round(Number(prodForm.priceYuan) * 100);
  const oldPriceFen = Math.round(Number(prodForm.oldPriceYuan) * 100);
  if (!priceFen || priceFen <= 0 || oldPriceFen < priceFen) {
    showToast('价格无效：现价须大于 0 且原价不低于现价');
    return;
  }
  const payload = {
    categoryId: Number(prodForm.categoryId),
    name: prodForm.name.trim(),
    description: prodForm.description.trim(),
    priceFen,
    oldPriceFen,
    emoji: prodForm.emoji.trim() || '🎁',
    artColor: prodForm.artColor.trim() || '#f4efff',
    stock: Number(prodForm.stock),
    status: prodForm.status
  };
  try {
    if (editingProductId.value) {
      await updateProduct(editingProductId.value, payload);
      showToast('商品已更新');
    } else {
      await createProduct(payload);
      showToast('新品已上架');
    }
    showProdForm.value = false;
    await Promise.all([loadProductsAndCategories(), loadOverview(), refreshProducts()]);
  } catch (error) {
    showToast(error.message || '保存商品失败');
  }
}

async function toggleProductStatus(p) {
  const next = p.status === 'ON_SALE' ? 'OFF_SHELF' : 'ON_SALE';
  try {
    await updateProductStatus(p.id, next);
    showToast(next === 'ON_SALE' ? '已重新上架' : '已下架');
    await Promise.all([loadProductsAndCategories(), loadOverview(), refreshProducts()]);
  } catch (error) {
    showToast(error.message || '切换状态失败');
  }
}

async function removeProduct(p) {
  try {
    await deleteProduct(p.id);
    showToast('商品已删除');
    await Promise.all([loadProductsAndCategories(), loadOverview(), refreshProducts()]);
  } catch (error) {
    showToast(error.message || '该商品有关联订单，建议改为下架');
  }
}

async function shipOrder(order) {
  const form = shipInputs[order.orderNo];
  try {
    await registerShipment(order.orderNo, {
      carrier: form.carrier.trim() || '顺丰速运',
      trackingNo: form.trackingNo.trim()
    });
    showToast(`订单 ${order.orderNo} 已登记发货`);
    await Promise.all([loadOrders(), loadOverview()]);
  } catch (error) {
    showToast(error.message || '发货失败');
  }
}

async function handleRefundDecision(rf, action) {
  try {
    await decideRefund(rf.refundNo, action, refundRemarks[rf.refundNo] || '');
    showToast(action === 'APPROVE' ? '已同意退款并回补库存' : '已驳回退款申请');
    await Promise.all([loadRefunds(), loadOrders(), loadOverview(), loadProductsAndCategories(), refreshProducts()]);
  } catch (error) {
    showToast(error.message || '处理售后失败');
  }
}

async function issueCoupon() {
  if (!couponForm.title.trim()) {
    showToast('请填写优惠券名称');
    return;
  }
  const discountFen = Math.round(Number(couponForm.discountYuan) * 100);
  const minSpendFen = Math.round(Number(couponForm.minSpendYuan) * 100);
  if (discountFen <= 0 || minSpendFen < 0) {
    showToast('优惠金额须大于 0，门槛不能为负');
    return;
  }
  try {
    await createCoupon({
      userId: Number(couponForm.userId),
      code: `MCH-${Date.now().toString().slice(-6)}`,
      title: couponForm.title.trim(),
      discountFen,
      minSpendFen
    });
    showToast('优惠券已定向发放');
    await loadCoupons();
  } catch (error) {
    showToast(error.message || '发放失败');
  }
}

async function addCategory() {
  if (!catForm.name.trim()) {
    showToast('请填写分类名称');
    return;
  }
  try {
    await createCategory({
      name: catForm.name.trim(),
      icon: catForm.icon.trim() || '✦',
      sortOrder: Number(catForm.sortOrder) || 0
    });
    catForm.name = '';
    showToast('分类已新增');
    await Promise.all([loadProductsAndCategories(), refreshCategories()]);
  } catch (error) {
    showToast(error.message || '新增分类失败');
  }
}

async function removeCategory(cat) {
  try {
    await deleteCategory(cat.id);
    showToast('分类已删除');
    await Promise.all([loadProductsAndCategories(), refreshCategories()]);
  } catch (error) {
    showToast(error.message || '删除分类失败');
  }
}

async function toggleUser(user) {
  const next = user.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE';
  try {
    await updateUserStatus(user.id, next);
    showToast(`账号 ${user.nickname} 已${next === 'ACTIVE' ? '启用' : '禁用'}`);
    await loadUsers();
  } catch (error) {
    showToast(error.message || '操作失败');
  }
}

onMounted(loadAll);
watch(isMerchant, val => { if (val) loadAll(); });
</script>

<template>
  <div class="panel-row" style="margin-bottom: 12px;">
    <button class="back-btn" style="margin: 0;" @click="router.push('/')">‹ 返回商城</button>
    <button v-if="isMerchant" class="text-btn" @click="loadAll">↻ 刷新数据</button>
  </div>

  <h2 class="page-heading">饷店商家工作台</h2>

  <div v-if="!isLoggedIn" class="panel-card" style="text-align: center; padding: 26px 16px;">
    <h3>请先登录商家账号</h3>
    <p class="sub-meta">商家工作台受服务端角色鉴权保护（HTTP 401 / 403）</p>
    <button class="primary-btn" style="margin-top: 12px;" @click="router.push('/login?redirect=/admin')">前往登录</button>
  </div>

  <div v-else-if="!isMerchant" class="panel-card" style="text-align: center; padding: 26px 16px;">
    <span class="status-pill danger">403 无访问权限</span>
    <h3 style="margin-top: 12px;">当前为普通买家账号</h3>
    <p class="sub-meta">仅商家（MERCHANT）或管理员（ADMIN）可管理商品、履约发货与审核售后。</p>
    <button class="primary-btn" style="margin-top: 12px;" @click="router.push('/login?redirect=/admin')">切换登录商家账号（merchant_chen）</button>
  </div>

  <template v-else>
    <section v-if="overview" class="kpi-grid">
      <div class="kpi-card">
        <small>累计成交额 (GMV)</small>
        <strong>{{ moneyFen(overview.gmvFen) }}</strong>
      </div>
      <div class="kpi-card">
        <small>全店订单 / 待发货</small>
        <strong>{{ overview.totalOrders }} / <em>{{ overview.pendingShipOrders }}</em></strong>
      </div>
      <div class="kpi-card">
        <small>待审核售后 / 已退款</small>
        <strong><em>{{ overview.pendingRefunds }}</em> / {{ overview.refundedOrders }}</strong>
      </div>
      <div class="kpi-card">
        <small>在售商品 / 用户数</small>
        <strong>{{ overview.onSaleProducts }} / {{ overview.totalUsers }}</strong>
      </div>
    </section>

    <div class="chip-row" style="margin-bottom: 14px;">
      <button class="chip" :class="{ active: tab === 'products' }" @click="tab = 'products'">商品管理</button>
      <button class="chip" :class="{ active: tab === 'orders' }" @click="tab = 'orders'; loadOrders()">订单履约</button>
      <button class="chip" :class="{ active: tab === 'refunds' }" @click="tab = 'refunds'; loadRefunds()">
        售后审核 <span v-if="overview?.pendingRefunds">({{ overview.pendingRefunds }})</span>
      </button>
      <button class="chip" :class="{ active: tab === 'coupons' }" @click="tab = 'coupons'; loadCoupons()">优惠券发放</button>
      <button class="chip" :class="{ active: tab === 'settings' }" @click="tab = 'settings'">分类与用户</button>
    </div>

    <!-- Tab 1: 商品管理 -->
    <template v-if="tab === 'products'">
      <div class="panel-row" style="margin-bottom: 10px;">
        <span class="sub-meta">共 {{ products.length }} 件商品（含下架）</span>
        <button class="pill-btn" @click="openCreateProduct">+ 新增商品</button>
      </div>

      <section v-if="showProdForm" class="panel-card">
        <h3>{{ editingProductId ? `编辑商品 #${editingProductId}` : '上架新商品' }}</h3>
        <label class="field-label">所属分类
          <select v-model.number="prodForm.categoryId">
            <option v-for="c in categories" :key="c.id" :value="c.id">{{ c.name }}</option>
          </select>
        </label>
        <label class="field-label">商品名称
          <input v-model="prodForm.name" placeholder="如：原木桌面收纳盒" />
        </label>
        <label class="field-label">简介描述
          <input v-model="prodForm.description" placeholder="一句话卖点描述" />
        </label>
        <div class="two-col">
          <label class="field-label">现价（元）
            <input type="number" step="0.1" v-model.number="prodForm.priceYuan" />
          </label>
          <label class="field-label">原价（元）
            <input type="number" step="0.1" v-model.number="prodForm.oldPriceYuan" />
          </label>
        </div>
        <div class="two-col">
          <label class="field-label">库存
            <input type="number" v-model.number="prodForm.stock" />
          </label>
          <label class="field-label">图标 Emoji
            <input v-model="prodForm.emoji" />
          </label>
        </div>
        <div class="row-actions" style="margin-top: 12px;">
          <button class="primary-btn" @click="saveProduct">保存商品</button>
          <button class="secondary-btn" @click="showProdForm = false">取消</button>
        </div>
      </section>

      <article v-for="p in products" :key="p.id" class="panel-card">
        <div class="panel-row">
          <div style="display: flex; align-items: center; gap: 10px; min-width: 0;">
            <span class="mini-art" :style="{ '--art': p.artColor || '#f4efff' }">{{ p.emoji }}</span>
            <div style="min-width: 0;">
              <strong>{{ p.name }}</strong>
              <p class="sub-meta">{{ p.categoryName }} · 现价 {{ moneyFen(p.priceFen) }} · 库存 {{ p.stock }} · 销量 {{ p.salesCount }}</p>
            </div>
          </div>
          <span class="status-pill" :class="{ danger: p.status !== 'ON_SALE' }">{{ p.status === 'ON_SALE' ? '在售' : '已下架' }}</span>
        </div>
        <div class="row-actions" style="margin-top: 10px; justify-content: flex-end;">
          <button class="text-btn" @click="openEditProduct(p)">编辑</button>
          <button class="text-btn" @click="toggleProductStatus(p)">{{ p.status === 'ON_SALE' ? '下架' : '上架' }}</button>
          <button class="text-btn danger-text" @click="removeProduct(p)">删除</button>
        </div>
      </article>
    </template>

    <!-- Tab 2: 订单履约 -->
    <template v-if="tab === 'orders'">
      <div class="chip-row" style="margin-bottom: 10px;">
        <button v-for="st in ['ALL','PAID','PENDING_PAYMENT','SHIPPED','COMPLETED','REFUNDED','CANCELLED']" :key="st" class="chip" :class="{ active: orderFilter === st }" @click="orderFilter = st; loadOrders()">
          {{ st === 'ALL' ? '全部' : STATUS_LABEL[st] }}
        </button>
      </div>

      <div v-if="!orders.length" class="empty"><b>暂无订单记录</b></div>
      <article v-for="o in orders" :key="o.orderNo" class="panel-card">
        <div class="panel-row">
          <strong class="sub-meta">{{ o.orderNo }} · 用户 #{{ o.userId }}</strong>
          <span class="status-pill">{{ STATUS_LABEL[o.status] || o.status }}</span>
        </div>
        <div v-for="it in o.items" :key="it.id" class="order-line">
          <span>{{ it.emoji }} {{ it.productName }} × {{ it.quantity }}</span>
          <span>{{ moneyFen(it.lineTotalFen) }}</span>
        </div>
        <div class="panel-row" style="margin-top: 8px;">
          <span class="sub-meta">{{ o.recipient }} · {{ o.phone }}</span>
          <strong class="price">{{ moneyFen(o.payableFen) }}</strong>
        </div>

        <div v-if="o.status === 'PAID' && shipInputs[o.orderNo]" class="sub-form" style="margin-top: 10px;">
          <div class="two-col">
            <label class="field-label" style="margin-top: 0;">承运商
              <input v-model="shipInputs[o.orderNo].carrier" />
            </label>
            <label class="field-label" style="margin-top: 0;">物流单号
              <input v-model="shipInputs[o.orderNo].trackingNo" />
            </label>
          </div>
          <button class="primary-btn" style="margin-top: 8px;" :data-ship-order="o.orderNo" @click="shipOrder(o)">登记发货</button>
        </div>
      </article>
    </template>

    <!-- Tab 3: 售后审核 -->
    <template v-if="tab === 'refunds'">
      <div class="chip-row" style="margin-bottom: 10px;">
        <button v-for="st in ['PENDING','ALL','APPROVED','REJECTED']" :key="st" class="chip" :class="{ active: refundFilter === st }" @click="refundFilter = st; loadRefunds()">
          {{ st === 'ALL' ? '全部售后' : REFUND_LABEL[st] }}
        </button>
      </div>

      <div v-if="!refunds.length" class="empty"><b>暂无该状态售后申请</b></div>
      <article v-for="rf in refunds" :key="rf.refundNo" class="panel-card">
        <div class="panel-row">
          <strong>{{ rf.refundNo }}</strong>
          <span class="status-pill" :class="{ danger: rf.status === 'REJECTED' }">{{ REFUND_LABEL[rf.status] || rf.status }}</span>
        </div>
        <p class="sub-meta">订单 {{ rf.orderNo }}（{{ STATUS_LABEL[rf.orderStatus] || rf.orderStatus }}）· 买家：{{ rf.nickname }}</p>
        <p style="margin: 6px 0; font-size: 13px;">申请金额：<strong class="price">{{ moneyFen(rf.amountFen) }}</strong> · 原因：{{ rf.reason }}</p>
        <p v-if="rf.merchantRemark" class="sub-meta">处理备注：{{ rf.merchantRemark }}</p>
        <div v-if="rf.status === 'PENDING'" class="sub-form">
          <label class="field-label" style="margin-top: 0;">审核备注（可选）
            <input v-model="refundRemarks[rf.refundNo]" placeholder="填写同意或驳回原因" />
          </label>
          <div class="two-col" style="margin-top: 8px;">
            <button class="primary-btn" :data-approve-refund="rf.refundNo" @click="handleRefundDecision(rf, 'APPROVE')">同意退款</button>
            <button class="secondary-btn danger-text" @click="handleRefundDecision(rf, 'REJECT')">驳回申请</button>
          </div>
        </div>
      </article>
    </template>

    <!-- Tab 4: 优惠券发放 -->
    <template v-if="tab === 'coupons'">
      <section class="panel-card">
        <h3>向指定顾客发放优惠券</h3>
        <label class="field-label">目标用户
          <select v-model.number="couponForm.userId">
            <option v-for="u in users" :key="u.id" :value="u.id">#{{ u.id }} {{ u.nickname }} (@{{ u.username }})</option>
          </select>
        </label>
        <label class="field-label">优惠券名称
          <input v-model="couponForm.title" />
        </label>
        <div class="two-col">
          <label class="field-label">减免金额（元）
            <input type="number" step="1" v-model.number="couponForm.discountYuan" />
          </label>
          <label class="field-label">使用门槛（元，0为无门槛）
            <input type="number" step="1" v-model.number="couponForm.minSpendYuan" />
          </label>
        </div>
        <button class="primary-btn" style="margin-top: 10px;" @click="issueCoupon">确认发放</button>
      </section>

      <section class="panel-card">
        <h3>全店已发放优惠券（{{ coupons.length }}）</h3>
        <div v-for="c in coupons" :key="c.id" class="coupon-row">
          <div>
            <strong>{{ c.title }}</strong>
            <p class="sub-meta">用户 #{{ c.userId }} · 满 {{ moneyFen(c.minSpendFen) }} 减 {{ moneyFen(c.discountFen) }} · {{ c.code }}</p>
          </div>
          <span class="status-pill">{{ c.status === 'AVAILABLE' ? '可用' : c.status === 'USED' ? '已用' : '过期' }}</span>
        </div>
      </section>
    </template>

    <!-- Tab 5: 分类与用户 -->
    <template v-if="tab === 'settings'">
      <section class="panel-card">
        <h3>商品分类管理</h3>
        <div class="two-col">
          <label class="field-label">新分类名称
            <input v-model="catForm.name" placeholder="如：户外露营" />
          </label>
          <label class="field-label">图标
            <input v-model="catForm.icon" placeholder="⛺" />
          </label>
        </div>
        <button class="primary-btn" style="margin-top: 10px; margin-bottom: 12px;" @click="addCategory">添加分类</button>

        <div v-for="c in categories" :key="c.id" class="coupon-row">
          <div>
            <strong>{{ c.icon }} {{ c.name }}</strong>
            <p class="sub-meta">ID #{{ c.id }} · 排序 {{ c.sortOrder }}</p>
          </div>
          <button class="text-btn danger-text" @click="removeCategory(c)">删除</button>
        </div>
      </section>

      <section class="panel-card">
        <h3>账号状态管理</h3>
        <div v-for="u in users" :key="u.id" class="coupon-row">
          <div style="display: flex; align-items: center; gap: 10px;">
            <span class="account-avatar">{{ u.avatar }}</span>
            <div>
              <strong>{{ u.nickname }}</strong>
              <p class="sub-meta">@{{ u.username }} · {{ u.role }}</p>
            </div>
          </div>
          <button class="pill-btn" :class="{ dangerBtn: u.status === 'ACTIVE' }" @click="toggleUser(u)">
            {{ u.status === 'ACTIVE' ? '禁用' : '启用' }}
          </button>
        </div>
      </section>
    </template>
  </template>
</template>
