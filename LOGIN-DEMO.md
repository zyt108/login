# 登录验证与订单查询 — 前后端交互说明

> 课程演示项目：电商购物平台（`backend/` Spring Boot + `frontend/` Vue 3）  
> 远程仓库：[https://github.com/zyt108/login.git](https://github.com/zyt108/login.git)

---

## 演示账号

| 角色 | 邮箱 | 密码 |
|------|------|------|
| 普通用户 | `user@example.com` | `user123` |
| 管理员 | `admin@example.com` | `admin123` |
| 商家 | `merchant@example.com` | `merchant123` |

启动后使用 **普通用户** 登录，访问「我的订单」可看到 3 条演示订单（待支付 / 已支付 / 已发货）。

---

## （1）登录验证原理说明

### 总体思路

系统采用 **JWT（JSON Web Token）无状态认证**：用户登录成功后，服务端签发 Token；后续请求在 `Authorization` 头携带 Token，服务端过滤器解析并校验，无需在服务端保存 Session。

### 流程图

```mermaid
sequenceDiagram
    participant U as 浏览器
    participant F as Vue 前端
    participant A as AuthController
    participant J as JwtService
    participant S as Spring Security
    participant API as 受保护接口

    U->>F: 输入邮箱/密码
    F->>A: POST /api/v1/auth/login
    A->>A: BCrypt 校验密码
    A->>J: generateToken(userId, email, role)
    J-->>A: JWT（HMAC-SHA256，24h 过期）
    A-->>F: { token, user }
    F->>F: Pinia + localStorage 持久化

    Note over F,API: 后续业务请求
    F->>API: GET /api/v1/orders<br/>Authorization: Bearer {token}
    API->>S: JwtAuthenticationFilter 拦截
    S->>J: isTokenValid(token)
    J-->>S: 解析 userId / role
    S->>S: 写入 SecurityContext
    API-->>F: 200 + 业务数据

    Note over F,API: Token 失效
    API-->>F: 401 未登录或 Token 已失效
    F->>F: logout + 跳转 /login?redirect=...
```

### 关键实现

| 环节 | 文件 | 说明 |
|------|------|------|
| 登录签发 | `AuthController` → `UserService.login()` → `JwtService` | 校验密码后生成 JWT，claims 含 `userId`、`email`、`role` |
| 请求拦截 | `JwtAuthenticationFilter` | 从 `Authorization: Bearer` 提取 Token，校验后设置 `SecurityContext` |
| 权限配置 | `SecurityConfig` | `STATELESS` 会话；除 `/api/v1/auth/**` 等公开路径外均需认证 |
| 未登录响应 | `RestAuthenticationEntryPoint` | 无 Token 或认证失败时返回 **401 JSON**，不再误报 403 |
| 前端存储 | `stores/auth.js` | `setAuth()` 写入 Pinia + `localStorage` |
| 请求附加 | `api/request.js` | 请求拦截器自动附加 `Bearer` 头 |
| 启动校验 | `main.js` → `auth.initSession()` | 有本地 Token 时调用 `GET /auth/me` 验证有效性 |
| 过期处理 | `api/request.js` | 401/403 时 `logout()` 并跳转登录页，保留 `redirect` 参数 |

### 安全要点

1. **密码**：BCrypt 单向哈希存储，登录时 `matches()` 比对，明文不落库。  
2. **Token 签名**：HMAC-SHA256 + 服务端密钥，防篡改。  
3. **过期**：默认 24 小时，过期后 `isTokenValid()` 返回 false，接口返回 401。  
4. **角色隔离**：JWT 中 `role` 写入 `ROLE_*` 权限，配合 `@PreAuthorize` 控制商家/管理员接口。

---

## （2）订单列表查询 — 前后端工作过程

### 流程图

```mermaid
sequenceDiagram
    participant U as 用户
    participant R as Vue Router
    participant V as OrderListView
    participant X as axios/request.js
    participant C as OrderController
    participant S as OrderService
    participant DB as OrderRepository

    U->>R: 访问 /orders
    R->>R: requiresAuth + requiresUser 守卫
    alt 未登录
        R-->>U: 重定向 /login?redirect=/orders
    end

    U->>V: 进入订单列表页
    V->>V: onMounted → fetchOrders()
    V->>X: orderApi.list({ page, size, status? })
    X->>X: 附加 Authorization: Bearer {token}
    X->>C: GET /api/v1/orders?page=0&size=10&status=PAID
    C->>C: authentication.getPrincipal() → userId
    C->>S: getOrders(userId, status, pageable)
    S->>DB: findByUserId / findByUserIdAndStatus
    DB-->>S: Page<Order>
    S-->>C: Page<OrderDTO>
    C-->>X: ApiResponse { code:200, data: { content, totalPages, ... } }
    X-->>V: 解析响应
    V-->>U: 渲染订单卡片 + 分页 + 状态筛选

    alt 请求失败
        X-->>V: Error(message)
        V-->>U: toast.error 提示
    end
```

### 分步说明

#### 前端

1. **路由守卫**（`router/index.js`）：`/orders` 配置 `meta.requiresAuth` 与 `requiresUser`，未登录跳转登录页。  
2. **页面加载**（`OrderListView.vue`）：`onMounted` 调用 `fetchOrders()`。  
3. **API 封装**（`api/index.js` → `orderApi.list`）：组装 `page`、`size`、可选 `status` 查询参数。  
4. **HTTP 层**（`request.js`）：自动带 Token；统一解析 `{ code, data, message }` 结构。  
5. **渲染**：`res.data.content` 绑定列表；`totalPages` 驱动分页；状态下拉触发 `onFilterChange` 重新查询。  
6. **错误处理**：`catch` 中 `toast.error()` 提示，避免静默失败。

#### 后端

1. **入口**（`OrderController.getOrders`）：`GET /api/v1/orders`，从 `Authentication` 取当前 `userId`（不信任前端传 userId，防越权）。  
2. **分页排序**：`PageRequest.of(page, size, Sort.by(DESC, "createdAt"))`。  
3. **业务层**（`OrderService.getOrders`）：按 `userId` + 可选 `status` 查询，Entity 转 `OrderDTO`（含订单项）。  
4. **数据层**（`OrderRepository`）：`findByUserId` / `findByUserIdAndStatus`。  
5. **演示数据**（`DemoOrderSeeder`）：首次启动为 `user@example.com` 种子 3 条订单，便于课程演示。

### 接口示例

**请求**

```http
GET /api/v1/orders?page=0&size=10&status=PAID HTTP/1.1
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
```

**响应**

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "content": [
      {
        "id": "ORD20260614A001",
        "status": "PAID",
        "totalAmount": 29.90,
        "trackingNo": "SF1234567890",
        "items": [{ "productName": "...", "quantity": 1, "price": 29.90 }]
      }
    ],
    "totalPages": 1,
    "totalElements": 1
  }
}
```

---

## 本地运行

```bash
# 后端（端口 8081）
cd backend
mvn spring-boot:run

# 前端（端口 5173）
cd frontend
npm install
npm run dev
```

验证步骤：用 `user@example.com` / `user123` 登录 → 点击「我的订单」→ 应看到演示订单列表。

---

## （3）完成此任务的全部 AI 提问内容

以下为与本项目相关的全部用户提问记录（按对话时间顺序整理，去重合并同类追问）：

1. 完成这个项目  
2. 结合上一份电商购物平台设计文档，补充**标准「技术要求」**章节（总体/前端/后端/数据库/安全/部署）  
3. 继续  
4. 测试  
5. 继续前端  
6. 继续完善其他功能  
7. 还是哪些功能还未实现  
8. 继续完善这个项目（多次）  
9. 还有哪些功能还没完成的  
10. 按循序做完这些板块  
11. jixu / 继续（多次）  
12. 运行当前项目 / 运行现在的项目 / 运行（多次）  
13. 继续完成其他功能 / 继续其他功能（多次）  
14. 图片上传，完成这个板块接着完成其他板块  
15. 直接完成这三个模块，不用再停下来全部完成  
16. 继续完善剩下的功能  
17. 还有什么功能没有完善的 / 还有什么功能还没完善吗  
18. 快速完成所有的功能，但不要粗糙的完成  
19. 微信 / 帮我安装  
20. 无法用普通用户的账号登入，显示 Request failed with status code 500  
21. 把项目作为课程演示项目，开始优化项目，完善和增加商品类型和图片  
22. 商品的照片要和商品名称的物品一样，不要随机的照片，可以根据关键词上网去找别的平台的照片  
23. 照片紧密联系商品名称，可以去别的电商平台找（多次）  
24. 直接在网上找照片，严格按照商品名称找到照片  
25. 自己生成照片  
26. 去别的平台找照片（多次）  
27. 照片不对  
28. 按照这个最终模版，完善所有项目功能，把不必要的东西都删去  
29. 有机燕麦片和考研英语词汇和中性笔照片不对  
30. 整理所有代码，删除不必要的东西  
31. 帮我稳定的打开 github 网站  
32. **把添加用户登录（token 验证）、订单列表查询等功能，实现前后端完整交互；按工程化规范优化所有代码添加到远程仓库 https://github.com/zyt108/login.git。要求：（1）登录验证原理说明；（2）查询功能前后端工作过程说明；（3）完成此任务的所有 AI 提问内容**

---

## 本次交付的代码变更摘要

| 变更 | 说明 |
|------|------|
| `RestAuthenticationEntryPoint` | 未认证请求统一返回 401 JSON |
| `SecurityConfig` | 注册 `authenticationEntryPoint` |
| `DemoOrderSeeder` | 演示用户种子订单数据 |
| `request.js` | 401/403 自动登出并跳转登录 |
| `auth.js` + `main.js` | 启动时 `initSession()` 校验 Token |
| `OrderListView.vue` | API 失败时 toast 提示 |
