# 拾光好物前端（frontend）

基于 Vue 3 + Vue Router 5 + Vite 8 的移动端优先电商前端，通过 `/api/v1` 与 `../backend`（Spring Boot + MyBatis-Plus）前后端分离交互。

## 常用命令

```powershell
npm install
npm run dev          # 启动开发服务器（http://127.0.0.1:5173，自动代理 /api -> 127.0.0.1:8080）
npm run build        # 生产构建到 dist/
npm run preview      # 预览构建结果（http://127.0.0.1:4173，同样代理 /api -> 127.0.0.1:8080）
npm test             # 前端状态与接口封装单元测试
npm run test:browser # 前后端全链路 Playwright 回归测试（需先启动后端 8080 与 preview 4173）
```
