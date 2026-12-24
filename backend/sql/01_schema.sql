-- ============================================================================
-- “饷店（拾光好物）”前后端分离电商系统 —— 数据库建表脚本 (MySQL 8.0+)
-- 共 14 张核心表：用户、收货地址、分类、商品、商品收藏、购物车、购物车明细、
-- 优惠券、订单、订单明细、支付记录、物流发货、商品评价、售后退款申请
-- ============================================================================

CREATE DATABASE IF NOT EXISTS xiangdian_shop
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE xiangdian_shop;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS refund_requests;
DROP TABLE IF EXISTS reviews;
DROP TABLE IF EXISTS shipments;
DROP TABLE IF EXISTS payments;
DROP TABLE IF EXISTS order_items;
DROP TABLE IF EXISTS orders;
DROP TABLE IF EXISTS coupons;
DROP TABLE IF EXISTS cart_items;
DROP TABLE IF EXISTS carts;
DROP TABLE IF EXISTS favorites;
DROP TABLE IF EXISTS addresses;
DROP TABLE IF EXISTS products;
DROP TABLE IF EXISTS categories;
DROP TABLE IF EXISTS users;
SET FOREIGN_KEY_CHECKS = 1;

-- 1. 用户表 (核心实体：支持登录密码校验、角色隔离及正常/禁用状态变化)
CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    username VARCHAR(40) NOT NULL COMMENT '登录用户名（唯一）',
    password_hash VARCHAR(128) NOT NULL COMMENT '加盐密码哈希',
    nickname VARCHAR(50) NOT NULL COMMENT '用户昵称',
    phone VARCHAR(20) NOT NULL COMMENT '手机号（唯一）',
    role VARCHAR(20) NOT NULL DEFAULT 'CUSTOMER' COMMENT '角色：CUSTOMER-买家/MERCHANT-商家/ADMIN-管理员',
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT '状态：ACTIVE-正常，DISABLED-禁用',
    avatar VARCHAR(32) NOT NULL DEFAULT '😺' COMMENT '头像图标',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_username (username),
    UNIQUE KEY uk_users_phone (phone),
    KEY idx_users_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 2. 收货地址表 (与用户 1:N，持久化管理默认与常用地址)
CREATE TABLE addresses (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '地址ID',
    user_id BIGINT NOT NULL COMMENT '所属用户ID',
    recipient VARCHAR(30) NOT NULL COMMENT '收件人姓名',
    phone VARCHAR(20) NOT NULL COMMENT '收件人手机号',
    address VARCHAR(120) NOT NULL COMMENT '详细收货地址',
    tag VARCHAR(20) NOT NULL DEFAULT '常用' COMMENT '地址标签（家/公司/学校等）',
    is_default TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否默认地址：1-是，0-否',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_addresses_user (user_id, is_default),
    CONSTRAINT fk_addresses_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户收货地址表';

-- 3. 商品分类表
CREATE TABLE categories (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '分类ID',
    name VARCHAR(30) NOT NULL COMMENT '分类名称（唯一）',
    icon VARCHAR(16) NOT NULL DEFAULT '•' COMMENT '分类图标',
    sort_order INT NOT NULL DEFAULT 0 COMMENT '排序值',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_categories_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品分类表';

-- 4. 商品表 (核心实体：支持上架/下架状态、实时库存与累计销量)
CREATE TABLE products (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '商品ID',
    category_id BIGINT NOT NULL COMMENT '所属分类ID',
    name VARCHAR(100) NOT NULL COMMENT '商品名称',
    description VARCHAR(300) NOT NULL DEFAULT '' COMMENT '商品简介',
    price_fen INT NOT NULL COMMENT '现价（单位：分）',
    old_price_fen INT NOT NULL COMMENT '原价（单位：分）',
    emoji VARCHAR(16) NOT NULL DEFAULT '🎁' COMMENT '商品视觉图标',
    art_color VARCHAR(16) NOT NULL DEFAULT '#f4efff' COMMENT '卡片背景色',
    stock INT NOT NULL DEFAULT 0 COMMENT '可用库存',
    sales_count INT NOT NULL DEFAULT 0 COMMENT '累计销量',
    status VARCHAR(20) NOT NULL DEFAULT 'ON_SALE' COMMENT '状态：ON_SALE-上架，OFF_SHELF-下架',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_products_category_status (category_id, status),
    KEY idx_products_name (name),
    KEY idx_products_price (price_fen),
    KEY idx_products_sales (sales_count),
    CONSTRAINT fk_products_category FOREIGN KEY (category_id) REFERENCES categories (id),
    CONSTRAINT chk_products_price CHECK (price_fen > 0 AND old_price_fen >= price_fen),
    CONSTRAINT chk_products_stock CHECK (stock >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品表';

-- 5. 商品收藏表 (拆解 用户-商品 收藏 M:N 关系)
CREATE TABLE favorites (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '收藏ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    product_id BIGINT NOT NULL COMMENT '商品ID',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_favorites_user_product (user_id, product_id),
    KEY idx_favorites_product (product_id),
    CONSTRAINT fk_favorites_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_favorites_product FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品收藏表';

-- 6. 购物车主表 (与用户 1:1，含版本号支持并发校验)
CREATE TABLE carts (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '购物车ID',
    user_id BIGINT NOT NULL COMMENT '顾客用户ID（唯一）',
    version INT NOT NULL DEFAULT 1 COMMENT '购物车版本号（乐观锁/防并发冲突）',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_carts_user_id (user_id),
    CONSTRAINT fk_carts_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='购物车主表';

-- 7. 购物车明细表 (拆解 购物车-商品 M:N 关系)
CREATE TABLE cart_items (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '购物车明细ID',
    cart_id BIGINT NOT NULL COMMENT '购物车ID',
    product_id BIGINT NOT NULL COMMENT '商品ID',
    quantity INT NOT NULL COMMENT '加购数量',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_cart_items_cart_product (cart_id, product_id),
    KEY idx_cart_items_product (product_id),
    CONSTRAINT fk_cart_items_cart FOREIGN KEY (cart_id) REFERENCES carts (id) ON DELETE CASCADE,
    CONSTRAINT fk_cart_items_product FOREIGN KEY (product_id) REFERENCES products (id),
    CONSTRAINT chk_cart_items_qty CHECK (quantity > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='购物车明细表';

-- 8. 优惠券表 (支持 可用/已使用/已过期 状态变化)
CREATE TABLE coupons (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '优惠券ID',
    user_id BIGINT NOT NULL COMMENT '所属用户ID',
    code VARCHAR(32) NOT NULL COMMENT '优惠券编码（唯一）',
    title VARCHAR(80) NOT NULL COMMENT '优惠券名称',
    discount_fen INT NOT NULL COMMENT '优惠金额（单位：分）',
    min_spend_fen INT NOT NULL DEFAULT 0 COMMENT '使用门槛金额（单位：分）',
    status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE' COMMENT '状态：AVAILABLE-可用，USED-已用，EXPIRED-过期',
    expired_at DATETIME NOT NULL COMMENT '过期时间',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发放时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_coupons_code (code),
    KEY idx_coupons_user_status (user_id, status),
    CONSTRAINT fk_coupons_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT chk_coupons_amount CHECK (discount_fen > 0 AND min_spend_fen >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户优惠券表';

-- 9. 订单主表 (核心实体：待支付->已支付->已发货->已完成 / 已取消 / 已退款)
CREATE TABLE orders (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '订单主键ID',
    order_no VARCHAR(32) NOT NULL COMMENT '业务订单号（唯一，如 SG20261217001）',
    user_id BIGINT NOT NULL COMMENT '下单顾客ID',
    coupon_id BIGINT NULL COMMENT '使用的优惠券ID（可空）',
    status VARCHAR(24) NOT NULL DEFAULT 'PENDING_PAYMENT' COMMENT '状态：PENDING_PAYMENT/PAID/SHIPPED/COMPLETED/CANCELLED/REFUNDED',
    subtotal_fen INT NOT NULL COMMENT '商品小计（单位：分）',
    discount_fen INT NOT NULL DEFAULT 0 COMMENT '优惠减免（单位：分）',
    shipping_fen INT NOT NULL DEFAULT 0 COMMENT '运费（单位：分）',
    payable_fen INT NOT NULL COMMENT '应付实付金额（单位：分）',
    recipient VARCHAR(30) NOT NULL COMMENT '收件人姓名快照',
    phone VARCHAR(20) NOT NULL COMMENT '收件人手机号快照',
    address VARCHAR(120) NOT NULL COMMENT '收货地址快照',
    idempotency_key VARCHAR(64) NULL COMMENT '下单幂等键（防重复提交）',
    cancel_reason VARCHAR(200) NULL COMMENT '取消原因',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '下单时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_orders_order_no (order_no),
    UNIQUE KEY uk_orders_idempotency_key (idempotency_key),
    KEY idx_orders_user_status (user_id, status),
    KEY idx_orders_created_at (created_at),
    CONSTRAINT fk_orders_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_orders_coupon FOREIGN KEY (coupon_id) REFERENCES coupons (id),
    CONSTRAINT chk_orders_amount CHECK (subtotal_fen >= 0 AND discount_fen >= 0 AND shipping_fen >= 0 AND payable_fen >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单主表';

-- 10. 订单明细表 (拆解 订单-商品 M:N 关系，独立保存成交快照)
CREATE TABLE order_items (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '订单明细ID',
    order_id BIGINT NOT NULL COMMENT '订单ID',
    product_id BIGINT NOT NULL COMMENT '商品ID',
    product_name VARCHAR(100) NOT NULL COMMENT '下单时商品名称快照',
    emoji VARCHAR(16) NOT NULL DEFAULT '🎁' COMMENT '商品图标快照',
    art_color VARCHAR(16) NOT NULL DEFAULT '#f4efff' COMMENT '背景色快照',
    unit_price_fen INT NOT NULL COMMENT '成交单价快照（单位：分）',
    quantity INT NOT NULL COMMENT '购买数量',
    line_total_fen INT NOT NULL COMMENT '明细小计（单位：分）',
    PRIMARY KEY (id),
    KEY idx_order_items_order (order_id),
    KEY idx_order_items_product (product_id),
    CONSTRAINT fk_order_items_order FOREIGN KEY (order_id) REFERENCES orders (id) ON DELETE CASCADE,
    CONSTRAINT fk_order_items_product FOREIGN KEY (product_id) REFERENCES products (id),
    CONSTRAINT chk_order_items_qty CHECK (quantity > 0 AND unit_price_fen > 0 AND line_total_fen > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单明细表';

-- 11. 支付记录表 (与订单 1:N，支持失败重试与幂等去重)
CREATE TABLE payments (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '支付记录ID',
    payment_no VARCHAR(32) NOT NULL COMMENT '支付单号（唯一）',
    order_id BIGINT NOT NULL COMMENT '订单ID',
    channel VARCHAR(20) NOT NULL COMMENT '支付渠道：WECHAT/ALIPAY/MOCK',
    amount_fen INT NOT NULL COMMENT '支付金额（单位：分）',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '支付状态：PENDING/SUCCESS/FAILED',
    provider_txn_id VARCHAR(64) NULL COMMENT '第三方渠道交易流水号（回调去重）',
    idempotency_key VARCHAR(64) NULL COMMENT '发起支付幂等键',
    paid_at DATETIME NULL COMMENT '支付成功时间',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_payments_payment_no (payment_no),
    UNIQUE KEY uk_payments_provider_txn (provider_txn_id),
    UNIQUE KEY uk_payments_idempotency_key (idempotency_key),
    KEY idx_payments_order (order_id),
    CONSTRAINT fk_payments_order FOREIGN KEY (order_id) REFERENCES orders (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付记录表';

-- 12. 物流发货表 (与订单 1:1，记录履约发货与签收)
CREATE TABLE shipments (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '物流记录ID',
    order_id BIGINT NOT NULL COMMENT '订单ID（唯一）',
    carrier VARCHAR(50) NOT NULL COMMENT '物流承运商（如顺丰速运、中通快递）',
    tracking_no VARCHAR(64) NOT NULL COMMENT '物流运单号（唯一）',
    status VARCHAR(20) NOT NULL DEFAULT 'IN_TRANSIT' COMMENT '状态：IN_TRANSIT-运输中，DELIVERED-已签收',
    shipped_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发货时间',
    delivered_at DATETIME NULL COMMENT '签收时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_shipments_order (order_id),
    UNIQUE KEY uk_shipments_tracking_no (tracking_no),
    CONSTRAINT fk_shipments_order FOREIGN KEY (order_id) REFERENCES orders (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='物流发货表';

-- 13. 商品评价表 (独立实体：关联订单、商品与用户)
CREATE TABLE reviews (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '评价ID',
    order_id BIGINT NOT NULL COMMENT '订单ID',
    product_id BIGINT NOT NULL COMMENT '商品ID',
    user_id BIGINT NOT NULL COMMENT '评价用户ID',
    rating TINYINT NOT NULL COMMENT '评分（1-5星）',
    content VARCHAR(500) NOT NULL COMMENT '评价正文',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '评价时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_reviews_order_product_user (order_id, product_id, user_id),
    KEY idx_reviews_product (product_id),
    KEY idx_reviews_user (user_id),
    CONSTRAINT fk_reviews_order FOREIGN KEY (order_id) REFERENCES orders (id),
    CONSTRAINT fk_reviews_product FOREIGN KEY (product_id) REFERENCES products (id),
    CONSTRAINT fk_reviews_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT chk_reviews_rating CHECK (rating BETWEEN 1 AND 5)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品评价表';

-- 14. 售后退款申请表 (买家申请 -> 商家审核同意/拒绝)
CREATE TABLE refund_requests (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '售后单ID',
    refund_no VARCHAR(32) NOT NULL COMMENT '售后单号（唯一，如 RF20261217001）',
    order_id BIGINT NOT NULL COMMENT '关联订单ID',
    user_id BIGINT NOT NULL COMMENT '申请用户ID',
    amount_fen INT NOT NULL COMMENT '申请退款金额（单位：分）',
    reason VARCHAR(200) NOT NULL COMMENT '退款原因说明',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '审核状态：PENDING-待审核，APPROVED-已同意退款，REJECTED-已拒绝',
    merchant_remark VARCHAR(200) NULL COMMENT '商家审核备注',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
    handled_at DATETIME NULL COMMENT '审核处理时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_refunds_refund_no (refund_no),
    KEY idx_refunds_order (order_id),
    KEY idx_refunds_status (status),
    CONSTRAINT fk_refunds_order FOREIGN KEY (order_id) REFERENCES orders (id),
    CONSTRAINT fk_refunds_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT chk_refunds_amount CHECK (amount_fen > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='售后退款申请表';
