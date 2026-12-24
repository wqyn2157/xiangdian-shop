INSERT INTO users (id, username, password_hash, nickname, phone, role, status, avatar, created_at) VALUES
(1, 'shiguang_demo', 'sha256$xiangdian2026$3de18076469b8b424c028811bcc1731c0b0cf12bbd50fe17b6858e30926e5e80', '拾光会员', '13800000001', 'CUSTOMER', 'ACTIVE', '😺', '2026-09-01 10:00:00'),
(2, 'lin_buyer', 'sha256$xiangdian2026$3de18076469b8b424c028811bcc1731c0b0cf12bbd50fe17b6858e30926e5e80', '林小满', '13800000002', 'CUSTOMER', 'ACTIVE', '🦊', '2026-09-12 14:20:00'),
(3, 'merchant_chen', 'sha256$xiangdian2026$3de18076469b8b424c028811bcc1731c0b0cf12bbd50fe17b6858e30926e5e80', '拾光严选店主', '13800000003', 'MERCHANT', 'ACTIVE', '🏪', '2026-08-20 09:00:00'),
(4, 'locked_user', 'sha256$xiangdian2026$3de18076469b8b424c028811bcc1731c0b0cf12bbd50fe17b6858e30926e5e80', '风险禁用账号', '13800000004', 'CUSTOMER', 'DISABLED', '🚫', '2026-10-05 16:40:00');

INSERT INTO addresses (id, user_id, recipient, phone, address, tag, is_default) VALUES
(1, 1, '拾光会员', '13800000001', '河南省濮阳市华龙区拾光路 1 号', '家', 1),
(2, 1, '拾光会员', '13800000001', '河南省濮阳市开发区黄河路科技园 B 座 402', '公司', 0),
(3, 2, '林小满', '13800000002', '河南省郑州市金水区文化路 88 号', '家', 1),
(4, 3, '拾光严选店主', '13800000003', '河南省濮阳市华龙区创业中心 8 号仓', '仓库', 1);

INSERT INTO categories (id, name, icon, sort_order) VALUES
(1, '家居', '⌂', 1),
(2, '食品', '♨', 2),
(3, '居家', '🕯', 3),
(4, '服饰', '♧', 4),
(5, '数码', '◉', 5);

INSERT INTO products (id, category_id, name, description, price_fen, old_price_fen, emoji, art_color, stock, sales_count, status) VALUES
(1, 1, '云朵柔软抱枕', '高回弹云感羽丝绒填充，可拆洗亲肤纯棉外套，适配沙发与卧室。', 3990, 5990, '☁️', '#f4efff', 42, 128, 'ON_SALE'),
(2, 1, '山野玻璃水杯', '高硼硅耐热锤纹玻璃杯，冷热两用，380ml 趁手容量。', 4500, 6800, '🥛', '#e8f7f3', 35, 96, 'ON_SALE'),
(3, 3, '晨雾香薰蜡烛', '天然大豆蜡配雪松白茶香调，持续燃烧约 35 小时，柔和助眠。', 5600, 7900, '🕯️', '#fff4dc', 24, 152, 'ON_SALE'),
(4, 4, '轻量通勤帆布包', '16 安加密水洗帆布，内置电脑隔层与侧袋，轻松装下 14 寸笔记本。', 7900, 10900, '👜', '#ffefea', 18, 74, 'ON_SALE'),
(5, 2, '无糖燕麦脆片', '低温烘焙澳洲燕麦搭配冻干草莓与扁桃仁，0 蔗糖高膳食纤维。', 2990, 3990, '🥣', '#fff2d9', 60, 210, 'ON_SALE'),
(6, 5, '口袋蓝牙音箱', '蓝牙 5.4 低延迟连接，IPX5 生活防水，满电续航 12 小时。', 9900, 13900, '🔊', '#e9f0ff', 15, 63, 'ON_SALE'),
(7, 3, '季节限定手织毛毯', '已售罄下架的秋冬季针织盖毯，用于演示商品下架状态与库存管理。', 12900, 16900, '🧶', '#f3ece6', 0, 45, 'OFF_SHELF');

INSERT INTO favorites (id, user_id, product_id, created_at) VALUES
(1, 1, 3, '2026-12-01 09:00:00'),
(2, 1, 6, '2026-12-10 14:15:00'),
(3, 2, 1, '2026-12-05 10:30:00'),
(4, 2, 5, '2026-12-06 11:20:00');

INSERT INTO carts (id, user_id, version) VALUES
(1, 1, 1),
(2, 2, 3),
(3, 3, 1);

INSERT INTO cart_items (id, cart_id, product_id, quantity) VALUES
(1, 1, 3, 1),
(2, 2, 1, 2),
(3, 2, 5, 1),
(4, 3, 6, 1);

INSERT INTO coupons (id, user_id, code, title, discount_fen, min_spend_fen, status, expired_at) VALUES
(1, 1, 'SG-NEW-10', '新人专享满 50 减 10 元券', 1000, 5000, 'AVAILABLE', '2027-12-31 23:59:59'),
(2, 1, 'SG-VIP-20', '拾光会员满 99 减 20 元券', 2000, 9900, 'AVAILABLE', '2027-12-31 23:59:59'),
(3, 1, 'SG-USED-05', '首单无门槛 5 元券', 500, 0, 'USED', '2027-06-30 23:59:59'),
(4, 2, 'SG-EXP-15', '秋季限定满 80 减 15 元券', 1500, 8000, 'EXPIRED', '2026-10-31 23:59:59');

INSERT INTO orders (id, order_no, user_id, coupon_id, status, subtotal_fen, discount_fen, shipping_fen, payable_fen, recipient, phone, address, idempotency_key, cancel_reason, created_at) VALUES
(1, 'SG20261201001', 1, 3, 'COMPLETED', 11200, 500, 0, 10700, '拾光会员', '13800000001', '河南省濮阳市华龙区拾光路 1 号', 'seed-order-001', NULL, '2026-12-01 10:15:00'),
(2, 'SG20261210002', 1, NULL, 'SHIPPED', 9900, 0, 0, 9900, '拾光会员', '13800000001', '河南省濮阳市华龙区拾光路 1 号', 'seed-order-002', NULL, '2026-12-10 15:30:00'),
(3, 'SG20261215003', 1, NULL, 'PAID', 12400, 0, 0, 12400, '拾光会员', '13800000001', '河南省濮阳市华龙区拾光路 1 号', 'seed-order-003', NULL, '2026-12-15 09:20:00'),
(4, 'SG20261217004', 1, NULL, 'PENDING_PAYMENT', 6980, 0, 0, 6980, '拾光会员', '13800000001', '河南省濮阳市华龙区拾光路 1 号', 'seed-order-004', NULL, '2026-12-17 18:10:00'),
(5, 'SG20261212005', 2, NULL, 'CANCELLED', 4500, 0, 0, 4500, '林小满', '13800000002', '河南省郑州市金水区文化路 88 号', 'seed-order-005', '拍错规格，重新选购', '2026-12-12 20:05:00'),
(6, 'SG20261205006', 2, NULL, 'COMPLETED', 9970, 0, 0, 9970, '林小满', '13800000002', '河南省郑州市金水区文化路 88 号', 'seed-order-006', NULL, '2026-12-05 11:45:00'),
(7, 'SG20261208007', 2, NULL, 'REFUNDED', 7900, 0, 0, 7900, '林小满', '13800000002', '河南省郑州市金水区文化路 88 号', 'seed-order-007', NULL, '2026-12-08 13:15:00'),
(8, 'SG20261218008', 2, NULL, 'PAID', 5600, 0, 0, 5600, '林小满', '13800000002', '河南省郑州市金水区文化路 88 号', 'seed-order-008', NULL, '2026-12-18 16:00:00');

INSERT INTO order_items (id, order_id, product_id, product_name, emoji, art_color, unit_price_fen, quantity, line_total_fen) VALUES
(1, 1, 3, '晨雾香薰蜡烛', '🕯️', '#fff4dc', 5600, 2, 11200),
(2, 2, 6, '口袋蓝牙音箱', '🔊', '#e9f0ff', 9900, 1, 9900),
(3, 3, 4, '轻量通勤帆布包', '👜', '#ffefea', 7900, 1, 7900),
(4, 3, 2, '山野玻璃水杯', '🥛', '#e8f7f3', 4500, 1, 4500),
(5, 4, 1, '云朵柔软抱枕', '☁️', '#f4efff', 3990, 1, 3990),
(6, 4, 5, '无糖燕麦脆片', '🥣', '#fff2d9', 2990, 1, 2990),
(7, 5, 2, '山野玻璃水杯', '🥛', '#e8f7f3', 4500, 1, 4500),
(8, 6, 5, '无糖燕麦脆片', '🥣', '#fff2d9', 2990, 2, 5980),
(9, 6, 1, '云朵柔软抱枕', '☁️', '#f4efff', 3990, 1, 3990),
(10, 7, 4, '轻量通勤帆布包', '👜', '#ffefea', 7900, 1, 7900),
(11, 8, 3, '晨雾香薰蜡烛', '🕯️', '#fff4dc', 5600, 1, 5600);

INSERT INTO payments (id, payment_no, order_id, channel, amount_fen, status, provider_txn_id, idempotency_key, paid_at, created_at) VALUES
(1, 'P20261201001', 1, 'WECHAT', 10700, 'SUCCESS', 'WX42000020261201001', 'seed-pay-001', '2026-12-01 10:16:12', '2026-12-01 10:15:30'),
(2, 'P20261210002', 2, 'ALIPAY', 9900, 'SUCCESS', 'ALI20261210002', 'seed-pay-002', '2026-12-10 15:31:05', '2026-12-10 15:30:20'),
(3, 'P20261215003', 3, 'WECHAT', 12400, 'SUCCESS', 'WX42000020261215003', 'seed-pay-003', '2026-12-15 09:21:40', '2026-12-15 09:20:50'),
(4, 'P20261217004', 4, 'WECHAT', 6980, 'FAILED', 'WX42000020261217004', 'seed-pay-004', NULL, '2026-12-17 18:11:00'),
(5, 'P20261217005', 4, 'MOCK', 6980, 'PENDING', NULL, 'seed-pay-005', NULL, '2026-12-17 18:12:30'),
(6, 'P20261205006', 6, 'ALIPAY', 9970, 'SUCCESS', 'ALI20261205006', 'seed-pay-006', '2026-12-05 11:46:18', '2026-12-05 11:45:40'),
(7, 'P20261208007', 7, 'WECHAT', 7900, 'SUCCESS', 'WX42000020261208007', 'seed-pay-007', '2026-12-08 13:16:00', '2026-12-08 13:15:20'),
(8, 'P20261218008', 8, 'WECHAT', 5600, 'SUCCESS', 'WX42000020261218008', 'seed-pay-008', '2026-12-18 16:01:05', '2026-12-18 16:00:25');

INSERT INTO shipments (id, order_id, carrier, tracking_no, status, shipped_at, delivered_at) VALUES
(1, 1, '顺丰速运', 'SF16880020261201', 'DELIVERED', '2026-12-01 16:00:00', '2026-12-03 11:20:00'),
(2, 2, '中通快递', 'ZTO78220020261210', 'IN_TRANSIT', '2026-12-11 09:30:00', NULL),
(3, 6, '京东物流', 'JDVA330020261205', 'DELIVERED', '2026-12-05 17:10:00', '2026-12-07 14:05:00');

INSERT INTO reviews (id, order_id, product_id, user_id, rating, content, created_at) VALUES
(1, 1, 3, 1, 5, '雪松白茶的香味很高级，点半小时整个房间都很舒缓，包装也精致！', '2026-12-04 20:10:00'),
(2, 6, 5, 2, 5, '配料表很干净，泡牛奶当早餐非常脆，无糖不腻会回购。', '2026-12-08 09:30:00'),
(3, 6, 1, 2, 4, '抱枕手感软糯，颜色温柔，唯一小遗憾是物流盒边角有点压痕。', '2026-12-08 09:35:00');

INSERT INTO refund_requests (id, refund_no, order_id, user_id, amount_fen, reason, status, merchant_remark, created_at, handled_at) VALUES
(1, 'RF20261209001', 7, 2, 7900, '尺寸比预期小一点，申请全额退款', 'APPROVED', '已核实未发货，同意全额原路退款', '2026-12-09 10:00:00', '2026-12-09 11:20:00'),
(2, 'RF20261209002', 6, 2, 9970, '误触测试售后申请', 'REJECTED', '订单已签收且商品完好，与顾客沟通后关闭', '2026-12-09 15:00:00', '2026-12-09 16:00:00'),
(3, 'RF20261219003', 8, 2, 5600, '临时出差不方便收货，申请未发货退款', 'PENDING', NULL, '2026-12-19 09:40:00', NULL);

ALTER TABLE users ALTER COLUMN id RESTART WITH 100;
ALTER TABLE addresses ALTER COLUMN id RESTART WITH 100;
ALTER TABLE categories ALTER COLUMN id RESTART WITH 100;
ALTER TABLE products ALTER COLUMN id RESTART WITH 100;
ALTER TABLE favorites ALTER COLUMN id RESTART WITH 100;
ALTER TABLE carts ALTER COLUMN id RESTART WITH 100;
ALTER TABLE cart_items ALTER COLUMN id RESTART WITH 100;
ALTER TABLE coupons ALTER COLUMN id RESTART WITH 100;
ALTER TABLE orders ALTER COLUMN id RESTART WITH 100;
ALTER TABLE order_items ALTER COLUMN id RESTART WITH 100;
ALTER TABLE payments ALTER COLUMN id RESTART WITH 100;
ALTER TABLE shipments ALTER COLUMN id RESTART WITH 100;
ALTER TABLE reviews ALTER COLUMN id RESTART WITH 100;
ALTER TABLE refund_requests ALTER COLUMN id RESTART WITH 100;
