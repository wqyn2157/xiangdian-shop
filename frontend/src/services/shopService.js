const API_BASE = (typeof import.meta !== 'undefined' && import.meta.env?.VITE_API_BASE) || '/api/v1';
const TOKEN_STORAGE_KEY = 'xiangdian-auth-token';

let authToken = readStoredToken();

function readStoredToken() {
  try {
    return (typeof localStorage !== 'undefined' ? localStorage.getItem(TOKEN_STORAGE_KEY) : null) || '';
  } catch {
    return '';
  }
}

export function getToken() {
  return authToken;
}

export function setToken(token) {
  authToken = token || '';
  try {
    if (typeof localStorage !== 'undefined') {
      if (authToken) localStorage.setItem(TOKEN_STORAGE_KEY, authToken);
      else localStorage.removeItem(TOKEN_STORAGE_KEY);
    }
  } catch {
    // ignore storage errors
  }
}

export function clearToken() {
  setToken('');
}

function buildQuery(params = {}) {
  const sp = new URLSearchParams();
  for (const [key, value] of Object.entries(params)) {
    if (value !== undefined && value !== null && value !== '') {
      sp.set(key, String(value));
    }
  }
  const qs = sp.toString();
  return qs ? `?${qs}` : '';
}

async function request(path, options = {}) {
  const headers = {
    ...(authToken ? { Authorization: `Bearer ${authToken}` } : {}),
    ...(options.body ? { 'Content-Type': 'application/json' } : {}),
    ...(options.headers || {})
  };
  const response = await fetch(`${API_BASE}${path}`, {
    ...options,
    headers,
    body: options.body ? JSON.stringify(options.body) : undefined
  });
  let payload = null;
  try {
    payload = await response.json();
  } catch {
    payload = null;
  }
  if (!response.ok) {
    const message = payload?.error?.message || payload?.message || `请求失败（HTTP ${response.status}）`;
    const err = new Error(message);
    err.status = response.status;
    err.code = payload?.error?.code || 'HTTP_ERROR';
    throw err;
  }
  return payload?.data;
}

// 认证
export async function loginApi(account, password) {
  return request('/auth/login', { method: 'POST', body: { account, password } });
}
export async function registerApi(body) {
  return request('/auth/register', { method: 'POST', body });
}
export async function getAuthMe() {
  return request('/auth/me');
}

// 分类
export async function getCategories() {
  return request('/categories');
}
export async function createCategory(body) {
  return request('/categories', { method: 'POST', body });
}
export async function updateCategory(id, body) {
  return request(`/categories/${id}`, { method: 'PUT', body });
}
export async function deleteCategory(id) {
  return request(`/categories/${id}`, { method: 'DELETE' });
}

// 商品（支持搜索、分类、价格区间与销量/价格排序）
export async function getProducts(params = {}) {
  const data = await request(`/products${buildQuery({ page: 1, pageSize: 50, ...params })}`);
  return data?.items || [];
}
export async function getAllProducts() {
  return getProducts({ includeAll: true, pageSize: 100 });
}
export async function getProductDetail(id) {
  return request(`/products/${id}`);
}
export async function createProduct(body) {
  return request('/products', { method: 'POST', body });
}
export async function updateProduct(id, body) {
  return request(`/products/${id}`, { method: 'PUT', body });
}
export async function updateProductStatus(id, status) {
  return request(`/products/${id}/status`, { method: 'PATCH', body: { status } });
}
export async function deleteProduct(id) {
  return request(`/products/${id}`, { method: 'DELETE' });
}

// 收藏
export async function getFavorites() {
  return request('/favorites');
}
export async function addFavorite(productId) {
  return request(`/favorites/${productId}`, { method: 'POST' });
}
export async function removeFavorite(productId) {
  return request(`/favorites/${productId}`, { method: 'DELETE' });
}

// 收货地址（MySQL 持久化）
export async function getAddresses() {
  return request('/addresses');
}
export async function createAddress(body) {
  return request('/addresses', { method: 'POST', body });
}
export async function updateAddress(id, body) {
  return request(`/addresses/${id}`, { method: 'PUT', body });
}
export async function setDefaultAddressApi(id) {
  return request(`/addresses/${id}/default`, { method: 'PATCH' });
}
export async function deleteAddressApi(id) {
  return request(`/addresses/${id}`, { method: 'DELETE' });
}

// 购物车
export async function getCart() {
  return request('/cart');
}
export async function addCartItem(productId, delta = 1) {
  return request('/cart/items', { method: 'POST', body: { productId, delta } });
}
export async function setCartItem(productId, quantity, cartVersion) {
  return request(`/cart/items/${productId}`, { method: 'PUT', body: { quantity, cartVersion } });
}
export async function removeCartItem(productId, cartVersion) {
  return request(`/cart/items/${productId}${buildQuery({ cartVersion })}`, { method: 'DELETE' });
}
export async function clearCart() {
  return request('/cart', { method: 'DELETE' });
}

// 用户与个人中心
export async function getUsers() {
  return request('/users');
}
export async function getProfileSummary() {
  return request('/users/me');
}
export async function updateSelfProfile(body) {
  return request('/users/me', { method: 'PUT', body });
}
export async function updateUserStatus(id, status) {
  return request(`/users/${id}/status`, { method: 'PATCH', body: { status } });
}

// 优惠券
export async function getCoupons(status) {
  return request(`/coupons${buildQuery({ status })}`);
}
export async function createCoupon(body) {
  return request('/coupons', { method: 'POST', body });
}
export async function deleteCoupon(id) {
  return request(`/coupons/${id}`, { method: 'DELETE' });
}

// 结算与订单全流程
export async function previewCheckout(payload) {
  return request('/checkout/preview', { method: 'POST', body: payload });
}
export async function createOrder(payload, idempotencyKey) {
  return request('/orders', {
    method: 'POST',
    headers: { 'Idempotency-Key': idempotencyKey },
    body: payload
  });
}
export async function getOrders(status) {
  const data = await request(`/orders${buildQuery({ status, page: 1, pageSize: 50 })}`);
  return data?.items || [];
}
export async function getOrderDetail(orderNo) {
  return request(`/orders/${encodeURIComponent(orderNo)}`);
}
export async function initiatePayment(orderNo, channel, idempotencyKey) {
  return request(`/orders/${encodeURIComponent(orderNo)}/payments`, {
    method: 'POST',
    headers: { 'Idempotency-Key': idempotencyKey },
    body: { channel }
  });
}
export async function notifyPaymentResult(payload) {
  return request('/payment-notifications', { method: 'POST', body: payload });
}
export async function registerShipment(orderNo, payload) {
  return request(`/orders/${encodeURIComponent(orderNo)}/shipment`, { method: 'POST', body: payload });
}
export async function confirmReceipt(orderNo) {
  return request(`/orders/${encodeURIComponent(orderNo)}/receipt`, { method: 'POST' });
}
export async function cancelOrder(orderNo, reason) {
  return request(`/orders/${encodeURIComponent(orderNo)}/cancellation`, { method: 'POST', body: { reason } });
}

// 售后退款
export async function applyRefund(orderNo, reason) {
  return request(`/orders/${encodeURIComponent(orderNo)}/refund`, { method: 'POST', body: { reason } });
}
export async function getMyRefunds() {
  return request('/refunds');
}
export async function getAdminRefunds(status) {
  return request(`/admin/refunds${buildQuery({ status })}`);
}
export async function decideRefund(refundNo, action, remark) {
  return request(`/admin/refunds/${encodeURIComponent(refundNo)}/decision`, {
    method: 'POST',
    body: { action, remark }
  });
}

// 评价
export async function getReviews(query) {
  const params = typeof query === 'object' && query !== null ? query : { productId: query };
  return request(`/reviews${buildQuery(params)}`);
}
export async function createReview(payload) {
  return request('/reviews', { method: 'POST', body: payload });
}
export async function deleteReview(id) {
  return request(`/reviews/${id}`, { method: 'DELETE' });
}

// 商家工作台
export async function getAdminOverview() {
  return request('/admin/overview');
}
export async function getAdminOrders(status) {
  const data = await request(`/admin/orders${buildQuery({ status, page: 1, pageSize: 50 })}`);
  return data?.items || [];
}
export async function getAdminCoupons(status) {
  return request(`/admin/coupons${buildQuery({ status })}`);
}
