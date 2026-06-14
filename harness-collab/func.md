# 功能资产总表

本文档是项目所有功能的资产登记表，记录每个功能的当前状态、负责人和关联文档。每次功能状态发生变更时，必须同步更新本表。

**最后更新**：2026-06-11

---

## 登录与订单查询演示（2026-06-11）

| 能力 | 状态 | 说明 |
|------|------|------|
| JWT 登录鉴权 | 🟢 已交付 | `POST /api/v1/auth/login`，Bearer Token 无状态认证 |
| Token 启动校验 | 🟢 已交付 | 前端 `initSession()` 调用 `GET /auth/me` |
| 401 统一处理 | 🟢 已交付 | `RestAuthenticationEntryPoint` + 前端自动跳转登录 |
| 订单列表查询 | 🟢 已交付 | `GET /api/v1/orders` 分页 + 状态筛选 |
| 演示订单种子 | 🟢 已交付 | `DemoOrderSeeder` 为 `user@example.com` 预置 3 条订单 |

详细原理与流程说明见根目录 [LOGIN-DEMO.md](../LOGIN-DEMO.md)。

---

## 功能列表

| 功能名称 | 状态 | 负责人 | 需求文档 | 设计文档 | API 文档 | 最后更新 |
|----------|------|--------|----------|----------|----------|----------|
| 电商购物平台（后端） | 🟢 已交付 | @developer | [平台需求](01-product-specs/ecommerce-platform-spec.md) | [平台设计](02-design-docs/ecommerce-platform-design.md) | [电商 API](04-api-docs/ecommerce-api.md) | 2026-06-12 |
| 电商购物平台（前端） | 🟢 已交付 | @developer | [平台需求](01-product-specs/ecommerce-platform-spec.md) | [平台设计](02-design-docs/ecommerce-platform-design.md) | — | 2026-06-12 |

**前端已覆盖模块**：认证（含忘记密码）、商品、分类、购物车、订单（第三方支付/取消/确认收货）、地址、优惠券领取与使用、轮播图、评价、售后、商家入驻/商品/订单（含 CSV 导出）、管理后台（含订单管理与导出）

**本轮新增（五板块）**：
1. 管理端订单列表 + 商家店铺订单视图
2. 优惠券领取（UserCoupon）+ perUserLimit 校验 + 结算仅用已领券
3. `application-prod.yml`（MySQL）+ 商品库存 `@Version` 乐观锁
4. Service/Controller 测试补充（**120+ 用例**，行覆盖率 **≥ 80%**）
5. 模拟支付网关（创建支付单 → 确认支付）

**质量门禁**：`mvn clean verify -Pharness-new` 已通过（206 用例，Checkstyle + SpotBugs + JaCoCo ≥ 80%）

**前端验证**：`npm run build` 已通过；管理端订单详情独立路由 `/admin/orders/:id`

**扩展功能（2026-06-12）**：
- 个人中心：修改昵称、修改密码
- 物流单号：发货时录入，订单详情/列表展示
- 我的订单：按状态筛选
- **Redis 购物车**（生产环境 `cart.storage=redis`）+ **商品详情 Redis 缓存**
- **物流轨迹查询**（模拟）：`GET /orders/{id}/logistics`
- **消息通知**（模拟短信）：订单状态变更自动推送站内信 + 短信日志
- **图片上传**：`POST /api/v1/uploads`，本地存储 + `/uploads/**` 静态访问
- **商家售后处理**：`GET/PUT /merchants/after-sales`
- **管理端数据概览**：`GET /admin/stats`
- **商家数据概览**：`GET /merchants/stats`
- **商品列表排序**：`sortBy=price|name|createdAt`，`sortDir=ASC|DESC`
- **评价/售后图片展示** + 商品详情多图画廊

**本轮新增（2026-06-11）**：
- **订单导出 CSV**：管理端 `GET /orders/admin/export`、商家 `GET /merchants/orders/export`
- **忘记密码**：`POST /auth/forgot-password` + `POST /auth/reset-password`（模拟邮件验证码）
- **支付/物流对接层**：微信/支付宝 `PaymentGateway`、快递鸟 `LogisticsProvider`（可配置切换）

**完善迭代（2026-06-12）**：
- **商家发货**：`POST /merchants/orders/{id}/ship` + 商家订单详情/物流
- **支付回调**：`POST /payments/callback`（模拟网关 webhook）+ 前端「模拟网关回调」
- **微信支付 Native**：`WechatPayApiClient`（simulated/live）、`POST /payments/wechat/notify`、前端二维码 +「模拟微信扫码支付」
- **订单/支付超时**：定时任务自动取消待支付订单、过期支付单
- **管理端用户管理**：`GET /admin/users`、禁用用户（登录拦截）
- **库存预警**：概览低库存统计 + Top5 列表
- **退款流程**：售后通过自动触发 `[REFUND-API]` 并标记 `REFUNDED`
- **邮件适配器**：`EmailSender` 可插拔；开发环境返回验证码 `devCode`
- **前端分页**：管理端订单/用户、商家订单、售后列表；消息 30s 轮询
- **Docker Compose**：`docker-compose.yml`（MySQL + Redis）

**质量门禁**：`mvn clean verify -Pharness-new` 已通过（230+ 用例，含微信支付测试）

**课程演示优化（2026-06-14）**：
- **6 大商品分类** + **18 个演示商品**（`DemoCatalogSeeder`），图片与商品名称语义匹配
- **本地演示资源**：`frontend/public/demo/`（商品图、分类封面、轮播图）
- **图片脚本**：`scripts/apply-verified-demo-images.ps1`（Pexels/Unsplash，一键下载）
- **首页**：`CategoryGrid` 分类导航 + 轮播图使用本地 `/demo/banners/`
- **图片容错**：`productImage.js` 过滤无效外链，fallback 本地占位图

**已清理（2026-06-14）**：旧 JD/Bing 抓取脚本、无用 JSON 清单（`product-image-urls.json`、`sources.json`）、`backend/spotbugs-exclude.xml` 重复配置、`.trae` 重复规则、构建缓存

---

## 状态说明

| 状态 | 含义 | 下一步行动 |
|------|------|-----------|
| 🔵 规划中 | 功能已列入计划，尚未开始开发 | 创建需求文档，进入需求分析阶段 |
| 🟡 开发中 | 功能正在开发，代码尚未完成 | 完成编码实现，进入测试验证阶段 |
| 🟠 测试中 | 代码已完成，正在进行测试验证 | 完成测试，更新执行计划，进入文档同步阶段 |
| 🟢 已交付 | 功能已完成所有阶段，CI 已通过 | 无（持续维护） |
| ⚫ 已废弃 | 功能已下线或不再维护 | 归档相关文档 |

---

## 使用说明

### 新增功能记录

当开始一个新功能时，在表格中新增一行：

```markdown
| {功能名称} | 🔵 规划中 | @{负责人} | — | — | — | {今日日期} |
```

### 更新功能状态

随着功能推进，逐步填充文档链接并更新状态：

1. **需求分析完成**：填写需求文档链接，状态改为 `🟡 开发中`
2. **设计完成**：填写设计文档链接
3. **测试开始**：状态改为 `🟠 测试中`
4. **文档同步完成**：填写 API 文档链接
5. **CI 通过**：状态改为 `🟢 已交付`，更新最后更新日期

### 文档路径格式

文档链接使用相对路径，格式为：

- 需求文档：`01-product-specs/{功能英文名}-spec.md`
- 设计文档：`02-design-docs/{功能英文名}-design.md`
- API 文档：`04-api-docs/{模块英文名}-api.md`

如功能尚无对应文档，填写 `—`（破折号）。
