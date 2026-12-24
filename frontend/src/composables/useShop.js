import { computed, reactive, readonly } from 'vue';
import {
  getToken,
  setToken,
  clearToken,
  loginApi,
  registerApi,
  getCategories,
  getProducts,
  getCart,
  addCartItem,
  setCartItem,
  removeCartItem,
  getProfileSummary,
  getCoupons,
  getAddresses,
  getFavorites,
  addFavorite,
  removeFavorite
} from '../services/shopService.js';

const state = reactive({
  user: null,
  categories: [],
  products: [],
  cart: [],
  cartVersion: 1,
  cartTotalFen: 0,
  profile: null,
  coupons: [],
  addresses: [],
  favorites: [],
  category: '全部',
  slide: 0,
  loading: false
});

const toast = reactive({ message: '', visible: false });
const isLoggedIn = computed(() => Boolean(state.user));
const isMerchant = computed(() => ['MERCHANT', 'ADMIN'].includes(state.user?.role));
const cartCount = computed(() => state.cart.reduce((count, item) => count + item.quantity, 0));
const cartTotalFen = computed(() => state.cartTotalFen);
const defaultAddress = computed(() => state.addresses.find(a => a.isDefault) || state.addresses[0] || null);
const favoriteIdSet = computed(() => new Set(state.favorites.map(p => p.id)));
let toastTimer;

function showToast(message) {
  clearTimeout(toastTimer);
  toast.message = message;
  toast.visible = true;
  toastTimer = setTimeout(() => { toast.visible = false; }, 2200);
}

function applyCart(cartVo) {
  if (!cartVo) return;
  state.cart = cartVo.items || [];
  state.cartVersion = cartVo.version ?? 1;
  state.cartTotalFen = cartVo.totalFen ?? 0;
}

function clearUserSessionState() {
  state.user = null;
  state.profile = null;
  state.cart = [];
  state.cartVersion = 1;
  state.cartTotalFen = 0;
  state.coupons = [];
  state.addresses = [];
  state.favorites = [];
}

async function refreshCategories() {
  state.categories = (await getCategories()) || [];
}

async function refreshProducts(params = {}) {
  state.products = (await getProducts(params)) || [];
}

async function refreshCart() {
  if (!getToken()) return null;
  const cartVo = await getCart();
  applyCart(cartVo);
  return cartVo;
}

async function refreshAddresses() {
  if (!getToken()) return [];
  state.addresses = (await getAddresses()) || [];
  return state.addresses;
}

async function refreshFavorites() {
  if (!getToken()) return [];
  state.favorites = (await getFavorites()) || [];
  return state.favorites;
}

async function refreshProfile() {
  if (!getToken()) return null;
  const [profile, coupons, addresses, favorites] = await Promise.all([
    getProfileSummary(),
    getCoupons(),
    getAddresses(),
    getFavorites()
  ]);
  state.profile = profile;
  state.user = profile?.user || null;
  state.coupons = coupons || [];
  state.addresses = addresses || [];
  state.favorites = favorites || [];
  return profile;
}

async function hydrateUserSession() {
  if (!getToken()) {
    clearUserSessionState();
    return false;
  }
  try {
    await Promise.all([refreshCart(), refreshProfile()]);
    return true;
  } catch (error) {
    if (error.status === 401 || error.status === 403) {
      clearToken();
      clearUserSessionState();
    }
    return false;
  }
}

async function initialize() {
  state.loading = true;
  try {
    const [categories, products] = await Promise.all([
      getCategories(),
      getProducts()
    ]);
    state.categories = categories || [];
    state.products = products || [];
  } catch (error) {
    showToast(error.message || '后端连接失败，请确认 Spring Boot 服务已启动');
  } finally {
    state.loading = false;
  }
  await hydrateUserSession();
}

async function login(account, password) {
  const res = await loginApi(account, password);
  setToken(res.token);
  state.user = res.user;
  await Promise.all([refreshCart(), refreshProfile()]);
  showToast(`欢迎回来，${res.user.nickname}`);
  return res.user;
}

async function register(body) {
  const res = await registerApi(body);
  setToken(res.token);
  state.user = res.user;
  await Promise.all([refreshCart(), refreshProfile()]);
  showToast(`注册成功，欢迎 ${res.user.nickname}`);
  return res.user;
}

function logout() {
  clearToken();
  clearUserSessionState();
  showToast('已退出登录');
}

async function addToCart(productId) {
  if (!getToken()) {
    showToast('请先登录后加入购物车');
    return false;
  }
  try {
    const cartVo = await addCartItem(productId, 1);
    applyCart(cartVo);
    showToast('已加入购物车');
    return true;
  } catch (error) {
    showToast(error.message || '加入失败，请重试');
    return false;
  }
}

async function changeQuantity(productId, delta) {
  if (!getToken()) return;
  try {
    const current = state.cart.find(item => item.productId === productId);
    if (!current) throw new Error('购物车中不存在该商品');
    const nextQty = current.quantity + delta;
    const cartVo = nextQty <= 0
      ? await removeCartItem(productId, state.cartVersion)
      : await setCartItem(productId, nextQty, state.cartVersion);
    applyCart(cartVo);
  } catch (error) {
    if (error.code === 'CART_VERSION_CONFLICT') {
      await refreshCart();
    }
    showToast(error.message || '更新购物车失败');
  }
}

async function removeFromCart(productId) {
  if (!getToken()) return;
  try {
    const cartVo = await removeCartItem(productId, state.cartVersion);
    applyCart(cartVo);
    showToast('已从购物车移除');
  } catch (error) {
    if (error.code === 'CART_VERSION_CONFLICT') {
      await refreshCart();
    }
    showToast(error.message || '删除商品失败');
  }
}

async function toggleFavorite(productId) {
  if (!getToken()) {
    showToast('请先登录后收藏商品');
    return false;
  }
  try {
    const existed = favoriteIdSet.value.has(productId);
    if (existed) {
      await removeFavorite(productId);
      showToast('已取消收藏');
    } else {
      await addFavorite(productId);
      showToast('已加入我的收藏');
    }
    await refreshFavorites();
    return !existed;
  } catch (error) {
    showToast(error.message || '收藏操作失败');
    return false;
  }
}

function selectCategory(category) { state.category = category; }
function selectSlide(index) { state.slide = index; }
function dispose() { clearTimeout(toastTimer); }

export function useShop() {
  return {
    state: readonly(state),
    toast: readonly(toast),
    isLoggedIn,
    isMerchant,
    cartCount,
    cartTotalFen,
    defaultAddress,
    favoriteIdSet,
    initialize,
    login,
    register,
    logout,
    refreshCategories,
    refreshProducts,
    refreshCart,
    refreshProfile,
    refreshAddresses,
    refreshFavorites,
    addToCart,
    changeQuantity,
    removeFromCart,
    toggleFavorite,
    showToast,
    selectCategory,
    selectSlide,
    dispose
  };
}
