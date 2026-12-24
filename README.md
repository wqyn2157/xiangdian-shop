# 拾光好物 / 饷店 —— 前后端分离微型电商系统

本项目采用前后端分离架构（项目目录名：`xiangdian-shop`）：

- `frontend/`：Vue 3 + Vue Router 5 + Vite 8 移动端优先前端（由原 `micro-shop` 迁入并接入真实后端 REST API）
- `backend/`：Spring Boot 3.5 + MyBatis-Plus 3.5 + MySQL 8 后端服务（对应“实验八 数据库与后端代码搭建”）

## 目录概览

```text
xiangdian-shop/
├── frontend/                   # Vue 3 前端项目（端口 5173 / 预览 4173，/api 代理到 8080）
│   ├── src/
│   │   ├── services/shopService.js  # REST API 客户端 (/api/v1/...)
│   │   ├── composables/useShop.js   # 全局响应式状态
│   │   ├── views/                   # 首页/分类/商品详情/购物车/确认订单/订单列表/订单详情/我的
│   │   └── components/              # 商品卡片/轮播/底部导航
│   └── tests/                       # 单元测试与全栈 Playwright 浏览器测试
└── backend/                    # Spring Boot + MyBatis-Plus 后端项目（端口 8080）
    ├── sql/
    │   ├── 01_schema.sql            # MySQL 8 建库建表脚本（11 张表）
    │   ├── 02_seed_data.sql         # 测试数据初始化（覆盖各业务状态）
    │   ├── 03_crud_queries.sql      # 常用增删改查及联查 SQL
    │   └── er_diagram.md            # 核心实体、关系表与 Mermaid E-R 图
    ├── http/api-tests.http          # IntelliJ IDEA 内置 HTTP Client 测试脚本
    └── src/main/java/com/xiangdian/shop/
        ├── common/                  # ApiResponse、BizException、GlobalExceptionHandler
        ├── config/                  # MyBatis-Plus 分页插件、CORS 配置
        ├── entity/                  # 11 个数据库表实体类
        ├── mapper/                  # 11 个 Mapper 接口 + XML 映射
        ├── dto/                     # 请求 DTO 与响应 VO（含参数校验）
        ├── service/                 # 业务逻辑与 @Transactional 事务控制
        └── controller/              # RESTful API 控制器
```

## 快速启动

### 方式一：连接本机 MySQL 8（推荐用于正式演示）

1. 在 MySQL 8 中依次执行：
   - `backend/sql/01_schema.sql`
   - `backend/sql/02_seed_data.sql`
2. 修改 `backend/src/main/resources/application.yml` 中的数据库密码（或设置环境变量 `DB_PASSWORD`）。
3. 启动后端（端口 `8080`）：
   ```powershell
   cd backend
   D:\maven\apache-maven-3.9.16\bin\mvn.cmd spring-boot:run
   ```
   也可直接用 IntelliJ IDEA 打开 `backend/` 运行 `XiangdianShopApplication`。
4. 启动前端（端口 `5173`）：
   ```powershell
   cd frontend
   npm install
   npm run dev
   ```
   浏览器访问 `http://127.0.0.1:5173`。

### 方式二：零配置启动（内置 H2 MySQL 兼容模式）

无需修改 MySQL 密码，后端自动初始化全部 11 张表与测试数据：

```powershell
cd backend
D:\maven\apache-maven-3.9.16\bin\mvn.cmd spring-boot:run "-Dspring-boot.run.profiles=h2"
```

## 接口与测试验证

- **在线 API 文档（Knife4j / OpenAPI 3）**：后端启动后访问 `http://localhost:8080/doc.html`
- **后端单元测试（JUnit 5 + Mockito，20 个用例）**：覆盖 `ProductServiceImpl`、`CartServiceImpl`、`OrderServiceImpl`、`UserServiceImpl` 四大核心业务类
- **后端集成测试（Spring Boot Test + MockMvc + H2，6 个全链路用例）**：覆盖 `Controller -> Service -> Mapper -> Database` 完整调用链路（含认证鉴权、CRUD、正向履约评价闭环与售后退款库存回补）
- **一键执行后端全部测试**：`cd backend && mvn test`
- **IDEA HTTP Client**：在 IntelliJ IDEA 中打开 `backend/http/api-tests.http` 一键逐条发送 CRUD 与全链路请求
- **前端单元测试**：`cd frontend && npm test`
- **前后端全栈浏览器测试**：启动后端（8080）与 `npm run preview`（4173）后，在 `frontend/` 执行 `npm run test:browser`
- **团队协作规范**：基于 `main` 主干拉取 `feat/*` 功能分支开发，通过 GitHub Pull Request 代码评审并解决合并冲突后合入主干
