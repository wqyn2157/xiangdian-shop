-- ============================================================================
-- “饷店（拾光好物）”电商系统 —— 常用业务 SQL 语句集
-- 涵盖：查询(SELECT)、排序筛选、插入(INSERT)、更新(UPDATE)、删除(DELETE)、售后与收藏
-- ============================================================================

USE xiangdian_shop;

-- ----------------------------
-- 一、查询与排序类 SQL (SELECT)
-- ----------------------------

-- 1. 按分类、关键词、价格区间及销量降序分页查询在售商品
SELECT p.id, p.name, c.name AS category_name, p.price_fen, p.old_price_fen, p.stock, p.sales_count, p.status
FROM products p
INNER JOIN categories c ON p.category_id = c.id
WHERE p.status = 'ON_SALE'
  AND p.price_fen BETWEEN 2000 AND 10000
ORDER BY p.sales_count DESC, p.id ASC
LIMIT 20 OFFSET 0;

-- 2. 查询用户的收货地址簿（默认地址置顶）
SELECT id, recipient, phone, address, tag, is_default
FROM addresses
WHERE user_id = 1
ORDER BY is_default DESC, id DESC;

-- 3. 查询用户收藏的商品列表（联查分类与商品信息）
SELECT f.id AS favorite_id, p.id AS product_id, p.name, c.name AS category_name, p.price_fen, p.stock, f.created_at
FROM favorites f
INNER JOIN products p ON p.id = f.product_id
INNER JOIN categories c ON c.id = p.category_id
WHERE f.user_id = 1
ORDER BY f.created_at DESC;

-- 4. 查询用户购物车明细及实时总价
SELECT c.id AS cart_id, c.version, ci.product_id, p.name, p.price_fen, ci.quantity,
       (p.price_fen * ci.quantity) AS line_total_fen
FROM carts c
INNER JOIN cart_items ci ON ci.cart_id = c.id
INNER JOIN products p ON p.id = ci.product_id
WHERE c.user_id = 1
ORDER BY ci.id ASC;

-- 5. 查询全店待审核售后退款申请（商家工作台联查）
SELECT r.refund_no, o.order_no, u.nickname, r.amount_fen, r.reason, r.status, r.created_at
FROM refund_requests r
INNER JOIN orders o ON o.id = r.order_id
INNER JOIN users u ON u.id = r.user_id
WHERE r.status = 'PENDING'
ORDER BY r.created_at DESC;

-- 6. 统计各分类在售商品数与累计销量
SELECT c.id, c.name AS category_name,
       COUNT(p.id) AS on_sale_count,
       COALESCE(SUM(p.sales_count), 0) AS total_sales
FROM categories c
LEFT JOIN products p ON p.category_id = c.id AND p.status = 'ON_SALE'
GROUP BY c.id, c.name
ORDER BY c.sort_order ASC;

-- ----------------------------
-- 二、插入类 SQL (INSERT)
-- ----------------------------

-- 7. 新增收货地址
INSERT INTO addresses (user_id, recipient, phone, address, tag, is_default)
VALUES (1, '拾光会员', '13800000001', '河南省濮阳市华龙区人民路 66 号', '学校', 0);

-- 8. 收藏商品
INSERT INTO favorites (user_id, product_id)
VALUES (1, 2);

-- 9. 买家提交售后退款申请
INSERT INTO refund_requests (refund_no, order_id, user_id, amount_fen, reason, status)
VALUES ('RF20261220001', 3, 1, 12400, '商品多拍了一份，申请退款', 'PENDING');

-- ----------------------------
-- 三、更新类 SQL (UPDATE)
-- ----------------------------

-- 10. 下单原子扣减商品库存并累加销量
UPDATE products
SET stock = stock - 1, sales_count = sales_count + 1
WHERE id = 3 AND status = 'ON_SALE' AND stock >= 1;

-- 11. 商家同意退款并更新订单状态为 REFUNDED
UPDATE refund_requests
SET status = 'APPROVED', merchant_remark = '核实无误，同意原路退款', handled_at = NOW()
WHERE refund_no = 'RF20261219003' AND status = 'PENDING';

UPDATE orders
SET status = 'REFUNDED'
WHERE id = 8 AND status IN ('PAID', 'SHIPPED', 'COMPLETED');

-- 12. 切换默认收货地址
UPDATE addresses SET is_default = 0 WHERE user_id = 1;
UPDATE addresses SET is_default = 1 WHERE id = 2 AND user_id = 1;

-- ----------------------------
-- 四、删除类 SQL (DELETE)
-- ----------------------------

-- 13. 取消收藏商品
DELETE FROM favorites
WHERE user_id = 1 AND product_id = 2;

-- 14. 删除指定收货地址
DELETE FROM addresses
WHERE id = 2 AND user_id = 1;
