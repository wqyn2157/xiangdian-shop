# “饷店（拾光好物）”数据库设计说明与 E-R 图（14 张核心表）

## 一、核心实体与表清单

| 实体 | 对应表 | 生命周期 / 状态变化说明 |
| --- | --- | --- |
| 用户 | `users` | 含 `password_hash`、`role`（`CUSTOMER`/`MERCHANT`/`ADMIN`）及状态变化 `ACTIVE` ↔ `DISABLED` |
| 收货地址 | `addresses` | 与用户 1:N，支持增删改与默认地址标记 `is_default` |
| 商品分类 | `categories` | 维护目录分类（家居、食品、居家、服饰、数码）及排序 |
| 商品 | `products` | 状态变化 `ON_SALE` ↔ `OFF_SHELF`，含实时库存、销量、价格排序索引 |
| 商品收藏 | `favorites` | 拆解 `用户—商品` 收藏 M:N 关系，`(user_id, product_id)` 唯一 |
| 购物车 / 明细 | `carts` / `cart_items` | 用户与购物车 1:1（含 `version` 乐观锁），明细拆解 `购物车—商品` M:N |
| 优惠券 | `coupons` | 状态变化 `AVAILABLE` → `USED` / `EXPIRED`，支持用户领取与商家定向发放 |
| 订单 / 明细 | `orders` / `order_items` | 完整生命周期 `PENDING_PAYMENT` → `PAID` → `SHIPPED` → `COMPLETED` / `CANCELLED` / `REFUNDED` |
| 支付记录 | `payments` | 状态变化 `PENDING` → `SUCCESS` / `FAILED`，支持幂等与失败重试 |
| 物流发货 | `shipments` | 与订单 1:1，状态变化 `IN_TRANSIT` → `DELIVERED` |
| 商品评价 | `reviews` | 已完成订单中用户对商品发表的 1~5 星评分与文字评价 |
| 售后退款 | `refund_requests` | 买家申请退款 → 商家审核 `PENDING` → `APPROVED` / `REJECTED` |

## 二、E-R 图 (Mermaid)

```mermaid
erDiagram
    users ||--o{ addresses : "管理地址(1:N)"
    users ||--o{ favorites : "收藏(1:N)"
    users ||--|| carts : "拥有(1:1)"
    users ||--o{ coupons : "持有(1:N)"
    users ||--o{ orders : "下单(1:N)"
    users ||--o{ reviews : "评价(1:N)"
    users ||--o{ refund_requests : "申请售后(1:N)"
    categories ||--o{ products : "归类(1:N)"
    products ||--o{ favorites : "被收藏(1:N)"
    carts ||--o{ cart_items : "包含(1:N)"
    products ||--o{ cart_items : "加购(1:N)"
    orders ||--|{ order_items : "明细快照(1:N)"
    products ||--o{ order_items : "关联商品(1:N)"
    coupons ||--o{ orders : "核销(1:N)"
    orders ||--o{ payments : "支付记录(1:N)"
    orders ||--o| shipments : "物流发货(1:1)"
    orders ||--o{ reviews : "订单评价(1:N)"
    products ||--o{ reviews : "商品评价(1:N)"
    orders ||--o{ refund_requests : "售后退款(1:N)"
```
