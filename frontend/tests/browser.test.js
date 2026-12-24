import assert from 'node:assert/strict';
import { chromium } from 'playwright';

const baseUrl = process.env.SHOP_URL || 'http://127.0.0.1:4173';
const browser = await chromium.launch({ channel: 'chrome', headless: true });
const page = await browser.newPage({ viewport: { width: 390, height: 844 } });
const errors = [];
page.on('pageerror', error => errors.push(error.message));

async function count(selector, expected) {
  await page.waitForFunction(({ selector, expected }) => document.querySelectorAll(selector).length === expected, { selector, expected });
}
async function textContains(selector, expected) {
  await page.waitForFunction(({ selector, expected }) => document.querySelector(selector)?.textContent?.includes(expected), { selector, expected });
}

try {
  // 1. 游客浏览首页 & 分类排序
  await page.goto(baseUrl);
  await count('.product-card', 4);
  await page.locator('.tab[data-page="category"]').click();
  await count('.product-card', 6);
  await page.locator('[data-sort="price_asc"]').click();
  await textContains('.product-card:first-child .product-info h3', '无糖燕麦脆片');

  // 2. 买家登录（shiguang_demo / 123456）
  await page.locator('#topLoginBtn').click();
  await page.locator('#demoBuyerBtn').click();
  await page.locator('#loginSubmitBtn').click();
  await count('.product-card', 4);

  // 3. 买家试图进入工作台 -> 403 权限拦截提示
  await page.goto(`${baseUrl}/#/admin`);
  await textContains('main', '403 无访问权限');

  // 4. 商品详情收藏 + 加入购物车 + 下单支付 + 申请售后退款
  await page.goto(`${baseUrl}/#/product/2`);
  await textContains('h2', '山野玻璃水杯');
  await page.locator('#favToggleBtn').click();
  await textContains('#favToggleBtn', '已收藏');
  await page.locator('#detailAddBtn').click();
  await textContains('#toast', '已加入购物车');
  await page.locator('.tab[data-page="cart"]').click();
  await page.locator('#checkout').click();
  await textContains('.page-heading', '确认订单');
  await page.locator('#submitOrderBtn:not([disabled])').click();
  await textContains('.status-banner', '待付款');

  await page.locator('#paySuccessBtn').click();
  await textContains('.status-banner', '待发货');

  await page.locator('#openRefundBtn').click();
  await page.locator('#refundReasonInput').fill('测试售后退款流程');
  await page.locator('#submitRefundBtn').click();
  await textContains('main', '待商家审核');

  // 5. 切换商家账号（merchant_chen / 123456）进入工作台审核退款
  await page.goto(`${baseUrl}/#/login?redirect=/admin`);
  await page.locator('#demoMerchantBtn').click();
  await page.locator('#loginSubmitBtn').click();
  await textContains('.page-heading', '饷店商家工作台');
  await page.locator('.chip', { hasText: '售后审核' }).click();
  await page.locator('[data-approve-refund]').first().click();
  await textContains('#toast', '已同意退款');

  assert.deepEqual(errors, []);
  console.log('PASS: 游客排序、买家登录、403权限隔离、收藏、DB地址下单、支付、买家申请退款、商家审批退款全链路验证通过！');
} finally {
  await browser.close();
}
