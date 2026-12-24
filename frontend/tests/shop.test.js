import test from 'node:test';
import assert from 'node:assert/strict';
import { useShop } from '../src/composables/useShop.js';
import { moneyFen } from '../src/utils/money.js';

test('前后端分离鉴权与核心状态：登录、加购、改量、删除、收藏与退出', async () => {
  const catalog = [
    { id: 1, categoryId: 1, categoryName: '家居', name: '云朵柔软抱枕', priceFen: 3990, oldPriceFen: 5990, emoji: '☁️', artColor: '#f4efff', stock: 10 },
    { id: 2, categoryId: 1, categoryName: '家居', name: '山野玻璃水杯', priceFen: 4500, oldPriceFen: 6800, emoji: '🥛', artColor: '#e8f7f3', stock: 10 }
  ];
  let version = 1;
  let items = [];
  let favIds = new Set();

  const cartPayload = () => ({
    cartId: 1,
    userId: 1,
    version,
    totalCount: items.reduce((n, i) => n + i.quantity, 0),
    totalFen: items.reduce((n, i) => n + i.lineTotalFen, 0),
    items: items.map(i => ({ ...i }))
  });

  const ok = data => ({
    ok: true,
    status: 200,
    json: async () => ({ code: 0, message: 'ok', data })
  });

  const fail = (status, code, message) => ({
    ok: false,
    status,
    json: async () => ({ code: status, message, error: { code, message } })
  });

  globalThis.fetch = async (url, options = {}) => {
    const method = (options.method || 'GET').toUpperCase();
    const path = url.replace('/api/v1', '');
    if (method === 'POST' && path === '/auth/login') {
      return ok({ token: 'mock-jwt-token', user: { id: 1, username: 'shiguang_demo', nickname: '拾光会员', role: 'CUSTOMER', avatar: '😺' } });
    }
    if (method === 'GET' && path === '/categories') {
      return ok([{ id: 1, name: '家居', icon: '⌂', sortOrder: 1 }]);
    }
    if (method === 'GET' && path.startsWith('/products')) {
      return ok({ items: catalog, total: catalog.length });
    }
    if (!options.headers?.Authorization) {
      return fail(401, 'UNAUTHORIZED', '请先登录');
    }
    if (method === 'GET' && path === '/cart') return ok(cartPayload());
    if (method === 'GET' && path === '/users/me') {
      return ok({ user: { id: 1, username: 'shiguang_demo', nickname: '拾光会员', role: 'CUSTOMER', avatar: '😺' }, orderCounts: { ALL: 1 }, availableCoupons: 2, favoriteCount: favIds.size, addressCount: 1 });
    }
    if (method === 'GET' && path.startsWith('/coupons')) return ok([]);
    if (method === 'GET' && path === '/addresses') return ok([{ id: 1, recipient: '拾光会员', phone: '13800000001', address: '测试路 1 号', tag: '家', isDefault: true }]);
    if (method === 'GET' && path === '/favorites') return ok(catalog.filter(p => favIds.has(p.id)));
    if (method === 'POST' && path.startsWith('/favorites/')) {
      favIds.add(Number(path.split('/').pop()));
      return ok({ favorited: true });
    }
    if (method === 'DELETE' && path.startsWith('/favorites/')) {
      favIds.delete(Number(path.split('/').pop()));
      return ok({ favorited: false });
    }
    if (method === 'POST' && path === '/cart/items') {
      const body = JSON.parse(options.body);
      const product = catalog.find(p => p.id === body.productId);
      if (!product) return fail(404, 'PRODUCT_NOT_FOUND', '商品不存在');
      const existed = items.find(i => i.productId === product.id);
      if (existed) {
        existed.quantity += body.delta;
        existed.lineTotalFen = existed.quantity * existed.unitPriceFen;
      } else {
        items.push({
          productId: product.id,
          productName: product.name,
          emoji: product.emoji,
          artColor: product.artColor,
          unitPriceFen: product.priceFen,
          quantity: body.delta,
          lineTotalFen: product.priceFen * body.delta
        });
      }
      version += 1;
      return ok(cartPayload());
    }
    if (method === 'PUT' && path.startsWith('/cart/items/')) {
      const productId = Number(path.split('/').pop());
      const body = JSON.parse(options.body);
      const existed = items.find(i => i.productId === productId);
      existed.quantity = body.quantity;
      existed.lineTotalFen = existed.quantity * existed.unitPriceFen;
      version += 1;
      return ok(cartPayload());
    }
    if (method === 'DELETE' && path.startsWith('/cart/items/')) {
      const productId = Number(path.split('?')[0].split('/').pop());
      items = items.filter(i => i.productId !== productId);
      version += 1;
      return ok(cartPayload());
    }
    return fail(404, 'NOT_FOUND', '接口不存在');
  };

  const shop = useShop();
  try {
    await shop.initialize();
    assert.equal(shop.isLoggedIn.value, false);
    assert.equal(shop.state.products.length, 2);

    await shop.login('shiguang_demo', '123456');
    assert.equal(shop.isLoggedIn.value, true);
    assert.equal(shop.isMerchant.value, false);

    await shop.addToCart(1);
    await shop.addToCart(1);
    await shop.addToCart(2);
    assert.equal(shop.cartCount.value, 3);
    assert.equal(moneyFen(shop.cartTotalFen.value), '¥124.80');
    await shop.changeQuantity(1, -1);
    assert.equal(moneyFen(shop.cartTotalFen.value), '¥84.90');
    await shop.removeFromCart(2);
    assert.equal(shop.cartCount.value, 1);

    await shop.toggleFavorite(1);
    assert.equal(shop.favoriteIdSet.value.has(1), true);
    await shop.toggleFavorite(1);
    assert.equal(shop.favoriteIdSet.value.has(1), false);

    shop.logout();
    assert.equal(shop.isLoggedIn.value, false);
    assert.equal(shop.cartCount.value, 0);
  } finally {
    shop.dispose();
    delete globalThis.fetch;
  }
});
