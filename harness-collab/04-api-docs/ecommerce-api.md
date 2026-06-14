# 电商购物平台 API 文档

> **关联设计文档**：[电商购物平台技术设计](../02-design-docs/ecommerce-platform-design.md)  
> **文档版本**：v1.0  
> **创建时间**：2026-06-11  
> **最后更新**：2026-06-12  
> **负责人**：@developer

---

## 概述

- **基础路径**：`/api/v1`
- **API 版本**：v1
- **认证方式**：Bearer Token（`Authorization: Bearer {token}`）
- **内容类型**：`application/json`
- **统一响应格式**：`ApiResponse<T>`

```json
{
  "code": 200,
  "message": "success",
  "data": { }
}
```

---

## 接口列表

### 用户认证 `/api/v1/auth`

| 方法 | 路径 | 描述 | 认证 |
|------|------|------|------|
| POST | `/register` | 用户注册 | 否 |
| POST | `/login` | 用户登录 | 否 |
| GET | `/me` | 获取当前用户 | 是 |
| PUT | `/me` | 更新个人资料（用户名） | 是 |
| PUT | `/password` | 修改密码（登录态） | 是 |
| POST | `/forgot-password` | 发送密码重置验证码（模拟邮件 `[EMAIL-SIMULATED]`） | 否 |
| POST | `/reset-password` | 验证码重置密码 | 否 |

### 配置项

| 配置 | 开发默认 | 生产建议 | 说明 |
|------|----------|----------|------|
| `cart.storage` | `jpa` | `redis` | 购物车存储（Redis Hash） |
| `cache.product.enabled` | `false` | `true` | 商品详情 Redis 缓存 |
| `cache.product.ttl-seconds` | — | `300` | 商品缓存 TTL（秒） |
| `notification.sms.enabled` | `true` | `true` | 是否发送模拟短信（日志输出） |
| `logistics.provider` | `kdniao` | `kdniao` | 物流查询：`kdniao`（快递鸟模拟）或 `local` |
| `payment.gateway` | `third-party` | `third-party` | 支付网关模式（微信/支付宝适配器） |
| `payment.wechat.mode` | `simulated` | `live` | 微信支付：`simulated` 本地扫码模拟；`live` 调用微信统一下单 API |
| `payment.wechat.app-id` | — | 必填 | 微信 AppID |
| `payment.wechat.mch-id` | — | 必填 | 商户号 |
| `payment.wechat.api-key` | — | 必填 | API v2 密钥 |
| `payment.wechat.notify-url` | `http://localhost:8081/api/v1/payments/wechat/notify` | 公网 URL | 微信支付结果通知地址 |

### 支付回调 `/api/v1/payments`

| 方法 | 路径 | 描述 | 认证 |
|------|------|------|------|
| POST | `/callback` | 通用模拟支付回调（JSON） | 否 |
| POST | `/wechat/notify` | 微信支付 XML 通知（生产回调） | 否 |
| POST | `/wechat/simulate-notify` | 开发环境模拟微信扫码支付成功（JSON） | 是 |

创建支付单（`POST /orders/{id}/pay`）选择 `WECHAT` 时，响应 `data.codeUrl` 为 Native 扫码链接，前端展示二维码；开发环境可调用 `/wechat/simulate-notify` 完成支付。

### 消息通知 `/api/v1/notifications`

| 方法 | 路径 | 描述 | 认证 |
|------|------|------|------|
| GET | `/` | 通知列表（分页） | 是 |
| GET | `/unread-count` | 未读数量 | 是 |
| PUT | `/{id}/read` | 标记单条已读 | 是 |
| PUT | `/read-all` | 全部标记已读 | 是 |

订单状态变更（创建/支付/发货/完成/取消）时自动写入站内信，并模拟发送短信（后端日志 `[SMS-SIMULATED]`）。

### 图片上传 `/api/v1/uploads`

| 方法 | 路径 | 描述 | 认证 |
|------|------|------|------|
| POST | `/` | 上传单张图片（`multipart/form-data`，字段名 `file`） | 是 |

响应 `data.url` 为可访问路径，如 `/uploads/2026/06/abc.jpg`。开发环境通过 Vite 代理 `/uploads` 访问。

### 管理端统计 `/api/v1/admin`

| 方法 | 路径 | 描述 | 认证 |
|------|------|------|------|
| GET | `/stats` | 平台数据概览（用户/商品/订单/成交额/待办） | ADMIN |

### 商家售后 `/api/v1/merchants`

| 方法 | 路径 | 描述 | 认证 |
|------|------|------|------|
| GET | `/after-sales` | 店铺相关售后列表 | MERCHANT |
| PUT | `/after-sales/{id}` | 商家处理售后（`status` + `reply`） | MERCHANT |
| GET | `/stats` | 商家数据概览 | MERCHANT |

### 商品管理 `/api/v1/products`

列表与搜索支持排序参数：`sortBy`（`createdAt` / `price` / `name`）、`sortDir`（`ASC` / `DESC`）。

| 方法 | 路径 | 描述 | 认证 |
|------|------|------|------|
| GET | `/` | 分页查询商品 | 否 |
| GET | `/{id}` | 查询商品详情 | 否 |
| GET | `/search` | 关键词搜索 | 否 |
| POST | `/` | 创建商品 | ADMIN |
| PUT | `/{id}` | 更新商品 | ADMIN |
| DELETE | `/{id}` | 删除商品 | ADMIN |

### 分类管理 `/api/v1/categories`

| 方法 | 路径 | 描述 | 认证 |
|------|------|------|------|
| GET | `/` | 查询所有分类（按 `sortOrder` 升序） | 否 |
| GET | `/{id}` | 查询分类详情 | 否 |
| POST | `/` | 创建分类 | ADMIN |
| PUT | `/{id}` | 更新分类 | ADMIN |
| DELETE | `/{id}` | 删除分类 | ADMIN |

**CategoryDTO 字段**：`id`、`name`、`description`、`icon`（展示图标，如 emoji）、`sortOrder`（排序，越小越靠前）、`coverImage`（分类封面图 URL）、`createdAt`

**创建/更新请求体**（`CreateCategoryRequest` / `UpdateCategoryRequest`）：`name`、`description`、`icon`、`sortOrder`、`coverImage`

### 购物车 `/api/v1/cart`

| 方法 | 路径 | 描述 | 认证 |
|------|------|------|------|
| GET | `/` | 获取购物车 | 是 |
| POST | `/items` | 添加商品 | 是 |
| PUT | `/items/{itemId}` | 更新数量 | 是 |
| DELETE | `/items/{itemId}` | 删除商品 | 是 |
| DELETE | `/` | 清空购物车 | 是 |

### 订单管理 `/api/v1/orders`

| 方法 | 路径 | 描述 | 认证 |
|------|------|------|------|
| GET | `/` | 查询订单列表（可选 `status` 筛选） | 是 |
| GET | `/{id}` | 查询订单详情 | 是 |
| POST | `/` | 创建订单 | 是 |
| POST | `/{id}/pay` | 发起支付（返回交易号） | 是 |
| POST | `/{id}/pay/confirm` | 确认模拟支付完成 | 是 |
| GET | `/admin` | 管理端订单列表 | ADMIN |
| GET | `/admin/export` | 管理端导出订单 CSV（可选 `status`） | ADMIN |
| GET | `/admin/{id}` | 管理端订单详情 | ADMIN |
| POST | `/{id}/cancel` | 取消待支付订单（恢复库存） | 是 |
| POST | `/{id}/confirm` | 确认收货（SHIPPED → COMPLETED） | 是 |
| POST | `/{id}/ship` | 管理员发货（PAID → SHIPPED，需物流单号） | ADMIN |
| GET | `/{id}/logistics` | 查询物流轨迹（快递鸟模拟，可切换 `logistics.provider`） | 是 |
| GET | `/admin/{id}/logistics` | 管理员查询物流轨迹 | ADMIN |

**支付对接**：微信/支付宝网关适配器（日志前缀 `[WECHAT-PAY-API]` / `[ALIPAY-API]`），返回第三方风格 `paymentUrl`。

**物流对接**：默认 `logistics.provider=kdniao`（快递鸟模拟，日志 `[KDNIAO-API]`）；可设为 `local` 使用内置轨迹。

**发货请求体**：

```json
{ "trackingNo": "SF1234567890" }
```

**订单响应新增字段**：`trackingNo`（物流单号）、`shippedAt`（发货时间）

**订单状态**：`PENDING` → `PAID` → `SHIPPED` → `COMPLETED`；`PENDING` 可取消为 `CANCELLED`

### 商家管理 `/api/v1/merchants`

| 方法 | 路径 | 描述 | 认证 |
|------|------|------|------|
| POST | `/register` | 商家入驻申请 | 否 |
| POST | `/login` | 商家登录 | 否 |
| GET | `/me` | 当前商家信息 | MERCHANT |
| GET | `/orders` | 店铺相关订单列表 | MERCHANT |
| GET | `/orders/export` | 导出店铺订单 CSV（可选 `status`） | MERCHANT |
| GET | `/stats` | 商家数据概览 | MERCHANT |
| GET | `/after-sales` | 店铺售后列表 | MERCHANT |
| PUT | `/after-sales/{id}` | 商家处理售后 | MERCHANT |
| GET | `/products` | 商家商品列表 | MERCHANT |
| POST | `/products` | 商家创建商品 | MERCHANT |
| PUT | `/products/{id}` | 商家更新商品 | MERCHANT |
| DELETE | `/products/{id}` | 商家删除商品 | MERCHANT |
| GET | `/admin` | 商家列表（管理端） | ADMIN |
| PUT | `/admin/{id}/approve` | 审核通过 | ADMIN |
| PUT | `/admin/{id}/reject` | 审核拒绝 | ADMIN |

### 评价 `/api/v1/reviews`

| 方法 | 路径 | 描述 | 认证 |
|------|------|------|------|
| GET | `/product/{productId}` | 商品评价列表 | 否 |
| GET | `/user` | 用户评价列表 | 是 |
| POST | `/` | 创建评价 | 是 |
| DELETE | `/{id}` | 删除评价 | 是 |

### 售后 `/api/v1/after-sales`

| 方法 | 路径 | 描述 | 认证 |
|------|------|------|------|
| GET | `/user` | 用户售后列表 | 是 |
| GET | `/admin` | 管理端售后列表 | ADMIN |
| GET | `/{id}` | 售后详情 | 是 |
| POST | `/` | 提交售后申请 | 是 |
| PUT | `/admin/{id}` | 处理售后 | ADMIN |

### 收货地址 `/api/v1/addresses`

| 方法 | 路径 | 描述 | 认证 |
|------|------|------|------|
| GET | `/` | 地址列表 | 是 |
| GET | `/{id}` | 地址详情 | 是 |
| GET | `/default` | 默认地址 | 是 |
| POST | `/` | 创建地址 | 是 |
| PUT | `/{id}` | 更新地址 | 是 |
| DELETE | `/{id}` | 删除地址 | 是 |

### 优惠券 `/api/v1/coupons`

| 方法 | 路径 | 描述 | 认证 |
|------|------|------|------|
| GET | `/` | 分页查询 | 否 |
| GET | `/available` | 可领取优惠券列表 | 否 |
| GET | `/my` | 我的已领取优惠券 | 是 |
| POST | `/{id}/claim` | 领取优惠券 | 是 |
| GET | `/{id}` | 优惠券详情 | 否 |
| POST | `/` | 创建优惠券 | ADMIN |
| PUT | `/{id}` | 更新优惠券 | ADMIN |
| DELETE | `/{id}` | 删除优惠券 | ADMIN |

### 轮播图 `/api/v1/banners`

| 方法 | 路径 | 描述 | 认证 |
|------|------|------|------|
| GET | `/` | 轮播图列表 | 否 |
| GET | `/{id}` | 轮播图详情 | 否 |
| POST | `/` | 创建轮播图 | ADMIN |
| PUT | `/{id}` | 更新轮播图 | ADMIN |
| DELETE | `/{id}` | 删除轮播图 | ADMIN |

---

## 接口详情示例

### POST /api/v1/auth/login

**请求体**：

```json
{
  "email": "user@example.com",
  "password": "user123"
}
```

**响应（200）**：

```json
{
  "code": 200,
  "message": "Login successful",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiJ9...",
    "user": {
      "id": 2,
      "username": "testuser",
      "email": "user@example.com",
      "role": "USER"
    }
  }
}
```

### POST /api/v1/auth/forgot-password

**请求体**：

```json
{ "email": "user@example.com" }
```

**说明**：验证码通过模拟邮件发送，后端日志前缀 `[EMAIL-SIMULATED]`。

### POST /api/v1/auth/reset-password

**请求体**：

```json
{
  "email": "user@example.com",
  "code": "123456",
  "newPassword": "newpass123"
}
```

### POST /api/v1/orders

**请求头**：`Authorization: Bearer {token}`

**请求体**：

```json
{
  "address": "北京市朝阳区xxx街道",
  "phone": "13800138000",
  "remark": "尽快发货"
}
```

**响应（201）**：

```json
{
  "code": 201,
  "message": "订单创建成功",
  "data": {
    "id": "ORD20260611A1B2",
    "userId": 2,
    "status": "PENDING",
    "totalAmount": 299.00,
    "items": [
      {
        "productId": 1,
        "productName": "无线蓝牙耳机",
        "price": 299.00,
        "quantity": 1
      }
    ]
  }
}
```

---

## 错误码说明

| code | 含义 |
|------|------|
| 200 | 成功 |
| 201 | 创建成功 |
| 400 | 业务错误或参数校验失败 |
| 403 | 无权访问 |
| 404 | 资源不存在 |
| 500 | 系统内部错误 |
