# 电商购物平台技术设计文档

> **关联需求**：../01-product-specs/ecommerce-platform-spec.md  
> **文档状态**：草稿  
> **创建时间**：2026-06-10  
> **最后更新**：2026-06-11  
> **负责人**：@developer

---

## 概述

基于 Spring Boot 3.2 + Spring Security + JPA 实现电商购物平台，采用标准四层架构（Controller、Service、Domain、Repository），使用 JWT 进行身份认证，Redis 作为缓存和购物车存储，MySQL 作为主数据库。

---

## 架构设计

### 组件关系图

```mermaid
graph TD
    Client["客户端"] -->|HTTP 请求| Gateway["API Gateway"]
    Gateway --> UserController["UserController\n(controller)"]
    Gateway --> ProductController["ProductController\n(controller)"]
    Gateway --> CartController["CartController\n(controller)"]
    Gateway --> OrderController["OrderController\n(controller)"]
    
    UserController --> UserService["UserService\n(service)"]
    ProductController --> ProductService["ProductService\n(service)"]
    CartController --> CartService["CartService\n(service)"]
    OrderController --> OrderService["OrderService\n(service)"]
    
    UserService --> User["User\n(domain)"]
    UserService --> UserRepository["UserRepository\n(repository)"]
    
    ProductService --> Product["Product\n(domain)"]
    ProductService --> Category["Category\n(domain)"]
    ProductService --> ProductRepository["ProductRepository\n(repository)"]
    
    CartService --> CartItem["CartItem\n(domain)"]
    CartService --> CartRepository["CartRepository\n(repository)"]
    CartService --> ProductService
    
    OrderService --> Order["Order\n(domain)"]
    OrderService --> OrderItem["OrderItem\n(domain)"]
    OrderService --> OrderRepository["OrderRepository\n(repository)"]
    OrderService --> CartService
    OrderService --> ProductService
    
    UserRepository --> DB[(MySQL)]
    ProductRepository --> DB
    CartRepository --> DB
    OrderRepository --> DB
    
    CartService --> Redis[(Redis)]
    
    style UserController fill:#4A90D9,color:#fff
    style ProductController fill:#4A90D9,color:#fff
    style CartController fill:#4A90D9,color:#fff
    style OrderController fill:#4A90D9,color:#fff
    style UserService fill:#7B68EE,color:#fff
    style ProductService fill:#7B68EE,color:#fff
    style CartService fill:#7B68EE,color:#fff
    style OrderService fill:#7B68EE,color:#fff
    style User fill:#50C878,color:#fff
    style Product fill:#50C878,color:#fff
    style Category fill:#50C878,color:#fff
    style CartItem fill:#50C878,color:#fff
    style Order fill:#50C878,color:#fff
    style OrderItem fill:#50C878,color:#fff
    style UserRepository fill:#FF8C00,color:#fff
    style ProductRepository fill:#FF8C00,color:#fff
    style CartRepository fill:#FF8C00,color:#fff
    style OrderRepository fill:#FF8C00,color:#fff
```

### 数据流向

**用户注册流程**：
1. 客户端 POST `/api/v1/auth/register`
2. UserController 接收请求，参数校验
3. UserService 检查邮箱是否已存在
4. UserService 加密密码，创建 User 实体
5. UserRepository 保存到数据库
6. 返回 UserDTO

**商品浏览流程**：
1. 客户端 GET `/api/v1/products`
2. ProductController 接收分页参数
3. ProductService 调用 ProductRepository 分页查询
4. 返回 Page<ProductDTO>

**订单创建流程**：
1. 客户端 POST `/api/v1/orders`
2. OrderController 验证 JWT Token
3. OrderService 从 Redis 获取购物车
4. OrderService 创建 Order 和 OrderItem 实体
5. OrderRepository 保存订单
6. 清空 Redis 购物车
7. 返回 OrderDTO

**异常处理流程**：
1. Service 抛出业务异常（如 `ResourceNotFoundException`）
2. GlobalExceptionHandler 捕获异常
3. 返回标准错误响应格式

---

## 接口定义

### 基础路径

| 模块 | 基础路径 |
|------|----------|
| 用户认证 | `/api/v1/auth` |
| 商品管理 | `/api/v1/products` |
| 购物车 | `/api/v1/cart` |
| 订单管理 | `/api/v1/orders` |
| 分类管理 | `/api/v1/categories` |

### 用户认证接口

| 方法 | 路径 | 描述 | 认证 | 请求体 | 响应体 |
|------|------|------|------|--------|--------|
| POST | `/api/v1/auth/register` | 用户注册 | 否 | `RegisterRequest` | `UserDTO` |
| POST | `/api/v1/auth/login` | 用户登录 | 否 | `LoginRequest` | `LoginResponse` |
| GET | `/api/v1/auth/me` | 获取当前用户 | 需要 | — | `UserDTO` |

#### POST /api/v1/auth/register

**请求体**：
```json
{
  "username": "string",
  "email": "string",
  "password": "string"
}
```

| 字段名 | 类型 | 必填 | 校验规则 | 描述 |
|--------|------|------|----------|------|
| username | String | 是 | 长度 2-50 | 用户名 |
| email | String | 是 | 邮箱格式 | 用户邮箱 |
| password | String | 是 | 长度 6-100 | 用户密码 |

**响应示例（201 Created）**：
```json
{
  "code": 201,
  "message": "注册成功",
  "data": {
    "id": 1,
    "username": "zhangsan",
    "email": "zhangsan@example.com",
    "role": "USER",
    "createdAt": "2026-06-10T10:00:00Z"
  }
}
```

#### POST /api/v1/auth/login

**请求体**：
```json
{
  "email": "string",
  "password": "string"
}
```

**响应示例（200 OK）**：
```json
{
  "code": 200,
  "message": "登录成功",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "user": {
      "id": 1,
      "username": "zhangsan",
      "email": "zhangsan@example.com",
      "role": "USER"
    }
  }
}
```

### 商品管理接口

| 方法 | 路径 | 描述 | 认证 | 请求体 | 响应体 |
|------|------|------|------|--------|--------|
| GET | `/api/v1/products` | 分页查询商品 | 需要 | — | `Page<ProductDTO>` |
| GET | `/api/v1/products/{id}` | 查询商品详情 | 需要 | — | `ProductDTO` |
| POST | `/api/v1/products` | 创建商品 | 需要(ADMIN) | `CreateProductRequest` | `ProductDTO` |
| PUT | `/api/v1/products/{id}` | 更新商品 | 需要(ADMIN) | `UpdateProductRequest` | `ProductDTO` |
| DELETE | `/api/v1/products/{id}` | 删除商品 | 需要(ADMIN) | — | — |
| GET | `/api/v1/products/search` | 搜索商品 | 需要 | query 参数 | `Page<ProductDTO>` |

#### GET /api/v1/products

**请求参数**：

| 参数名 | 位置 | 类型 | 必填 | 默认值 | 描述 |
|--------|------|------|------|--------|------|
| page | query | Integer | 否 | 0 | 页码 |
| size | query | Integer | 否 | 10 | 每页数量 |
| categoryId | query | Long | 否 | — | 分类 ID |

**响应示例（200 OK）**：
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "content": [
      {
        "id": 1,
        "name": "商品名称",
        "description": "商品描述",
        "price": 99.99,
        "stock": 100,
        "category": {
          "id": 1,
          "name": "电子产品"
        },
        "images": ["https://example.com/img1.jpg"],
        "createdAt": "2026-06-10T10:00:00Z"
      }
    ],
    "totalElements": 100,
    "totalPages": 10,
    "number": 0,
    "size": 10
  }
}
```

#### POST /api/v1/products

**请求体**：
```json
{
  "name": "string",
  "description": "string",
  "price": 0.0,
  "stock": 0,
  "categoryId": 0,
  "images": ["string"]
}
```

### 购物车接口

| 方法 | 路径 | 描述 | 认证 | 请求体 | 响应体 |
|------|------|------|------|--------|--------|
| GET | `/api/v1/cart` | 获取购物车 | 需要 | — | `CartDTO` |
| POST | `/api/v1/cart/items` | 添加商品到购物车 | 需要 | `AddCartItemRequest` | `CartDTO` |
| PUT | `/api/v1/cart/items/{itemId}` | 更新购物车商品数量 | 需要 | `UpdateCartItemRequest` | `CartDTO` |
| DELETE | `/api/v1/cart/items/{itemId}` | 删除购物车商品 | 需要 | — | `CartDTO` |
| DELETE | `/api/v1/cart` | 清空购物车 | 需要 | — | — |

#### POST /api/v1/cart/items

**请求体**：
```json
{
  "productId": 0,
  "quantity": 0
}
```

**响应示例（200 OK）**：
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "userId": 1,
    "items": [
      {
        "id": 1,
        "productId": 1,
        "productName": "商品名称",
        "price": 99.99,
        "quantity": 2,
        "subtotal": 199.98
      }
    ],
    "totalPrice": 199.98,
    "totalCount": 2
  }
}
```

### 订单管理接口

| 方法 | 路径 | 描述 | 认证 | 请求体 | 响应体 |
|------|------|------|------|--------|--------|
| GET | `/api/v1/orders` | 查询订单列表 | 需要 | — | `Page<OrderDTO>` |
| GET | `/api/v1/orders/{id}` | 查询订单详情 | 需要 | — | `OrderDTO` |
| POST | `/api/v1/orders` | 创建订单 | 需要 | `CreateOrderRequest` | `OrderDTO` |
| POST | `/api/v1/orders/{id}/pay` | 支付订单 | 需要 | — | `OrderDTO` |

#### POST /api/v1/orders

**请求体**：
```json
{
  "address": "string",
  "phone": "string",
  "remark": "string"
}
```

**响应示例（201 Created）**：
```json
{
  "code": 201,
  "message": "订单创建成功",
  "data": {
    "id": "ORD202606100001",
    "userId": 1,
    "status": "PENDING",
    "totalAmount": 199.98,
    "address": "北京市朝阳区xxx街道",
    "phone": "13800138000",
    "remark": "尽快发货",
    "items": [
      {
        "productId": 1,
        "productName": "商品名称",
        "price": 99.99,
        "quantity": 2
      }
    ],
    "createdAt": "2026-06-10T10:00:00Z"
  }
}
```

### 分类管理接口

| 方法 | 路径 | 描述 | 认证 | 请求体 | 响应体 |
|------|------|------|------|--------|--------|
| GET | `/api/v1/categories` | 查询所有分类 | 需要 | — | `List<CategoryDTO>` |
| GET | `/api/v1/categories/{id}` | 查询分类详情 | 需要 | — | `CategoryDTO` |
| POST | `/api/v1/categories` | 创建分类 | 需要(ADMIN) | `CreateCategoryRequest` | `CategoryDTO` |
| PUT | `/api/v1/categories/{id}` | 更新分类 | 需要(ADMIN) | `UpdateCategoryRequest` | `CategoryDTO` |
| DELETE | `/api/v1/categories/{id}` | 删除分类 | 需要(ADMIN) | — | — |

---

## 数据模型

### 实体类

#### User 实体（表：t_user）

| 字段名 | Java 类型 | 数据库类型 | 约束 | 说明 |
|--------|-----------|-----------|------|------|
| id | Long | BIGINT | PK, AUTO_INCREMENT | 主键 |
| username | String | VARCHAR(50) | NOT NULL | 用户名 |
| email | String | VARCHAR(100) | NOT NULL, UNIQUE | 用户邮箱 |
| password | String | VARCHAR(255) | NOT NULL | 加密后的密码 |
| role | String | VARCHAR(20) | NOT NULL, DEFAULT 'USER' | 用户角色 |
| createdAt | LocalDateTime | DATETIME | NOT NULL | 创建时间 |
| updatedAt | LocalDateTime | DATETIME | NOT NULL | 更新时间 |
| deleted | Boolean | TINYINT(1) | NOT NULL, DEFAULT 0 | 逻辑删除 |

#### Product 实体（表：t_product）

| 字段名 | Java 类型 | 数据库类型 | 约束 | 说明 |
|--------|-----------|-----------|------|------|
| id | Long | BIGINT | PK, AUTO_INCREMENT | 主键 |
| name | String | VARCHAR(200) | NOT NULL | 商品名称 |
| description | String | TEXT | NULL | 商品描述 |
| price | BigDecimal | DECIMAL(10,2) | NOT NULL | 商品价格 |
| stock | Integer | INT | NOT NULL, DEFAULT 0 | 库存数量 |
| categoryId | Long | BIGINT | FK | 分类 ID |
| images | String | TEXT | NULL | 图片路径（JSON 数组） |
| createdAt | LocalDateTime | DATETIME | NOT NULL | 创建时间 |
| updatedAt | LocalDateTime | DATETIME | NOT NULL | 更新时间 |
| deleted | Boolean | TINYINT(1) | NOT NULL, DEFAULT 0 | 逻辑删除 |

#### Category 实体（表：t_category）

| 字段名 | Java 类型 | 数据库类型 | 约束 | 说明 |
|--------|-----------|-----------|------|------|
| id | Long | BIGINT | PK, AUTO_INCREMENT | 主键 |
| name | String | VARCHAR(50) | NOT NULL, UNIQUE | 分类名称 |
| description | String | VARCHAR(200) | NULL | 分类描述 |
| createdAt | LocalDateTime | DATETIME | NOT NULL | 创建时间 |
| updatedAt | LocalDateTime | DATETIME | NOT NULL | 更新时间 |
| deleted | Boolean | TINYINT(1) | NOT NULL, DEFAULT 0 | 逻辑删除 |

#### CartItem 实体（表：t_cart_item）

| 字段名 | Java 类型 | 数据库类型 | 约束 | 说明 |
|--------|-----------|-----------|------|------|
| id | Long | BIGINT | PK, AUTO_INCREMENT | 主键 |
| userId | Long | BIGINT | FK, NOT NULL | 用户 ID |
| productId | Long | BIGINT | FK, NOT NULL | 商品 ID |
| quantity | Integer | INT | NOT NULL, DEFAULT 1 | 数量 |
| createdAt | LocalDateTime | DATETIME | NOT NULL | 创建时间 |
| updatedAt | LocalDateTime | DATETIME | NOT NULL | 更新时间 |

#### Order 实体（表：t_order）

| 字段名 | Java 类型 | 数据库类型 | 约束 | 说明 |
|--------|-----------|-----------|------|------|
| id | String | VARCHAR(32) | PK | 订单号（格式：ORD+日期+流水号） |
| userId | Long | BIGINT | FK, NOT NULL | 用户 ID |
| status | String | VARCHAR(20) | NOT NULL | 订单状态 |
| totalAmount | BigDecimal | DECIMAL(12,2) | NOT NULL | 订单总金额 |
| address | String | VARCHAR(500) | NOT NULL | 收货地址 |
| phone | String | VARCHAR(20) | NOT NULL | 联系电话 |
| remark | String | VARCHAR(500) | NULL | 备注 |
| createdAt | LocalDateTime | DATETIME | NOT NULL | 创建时间 |
| updatedAt | LocalDateTime | DATETIME | NOT NULL | 更新时间 |

#### OrderItem 实体（表：t_order_item）

| 字段名 | Java 类型 | 数据库类型 | 约束 | 说明 |
|--------|-----------|-----------|------|------|
| id | Long | BIGINT | PK, AUTO_INCREMENT | 主键 |
| orderId | String | VARCHAR(32) | FK, NOT NULL | 订单号 |
| productId | Long | BIGINT | FK, NOT NULL | 商品 ID |
| productName | String | VARCHAR(200) | NOT NULL | 商品名称（快照） |
| price | BigDecimal | DECIMAL(10,2) | NOT NULL | 商品价格（快照） |
| quantity | Integer | INT | NOT NULL | 数量 |

### DTO 定义

#### UserDTO

| 字段名 | Java 类型 | 来源字段 | 说明 |
|--------|-----------|----------|------|
| id | Long | user.id | 用户 ID |
| username | String | user.username | 用户名 |
| email | String | user.email | 用户邮箱 |
| role | String | user.role | 用户角色 |
| createdAt | String | user.createdAt | 创建时间 |

#### ProductDTO

| 字段名 | Java 类型 | 来源字段 | 说明 |
|--------|-----------|----------|------|
| id | Long | product.id | 商品 ID |
| name | String | product.name | 商品名称 |
| description | String | product.description | 商品描述 |
| price | BigDecimal | product.price | 商品价格 |
| stock | Integer | product.stock | 库存数量 |
| category | CategoryDTO | product.category | 分类信息 |
| images | List<String> | JSON 解析 | 图片列表 |
| createdAt | String | product.createdAt | 创建时间 |

#### CartDTO

| 字段名 | Java 类型 | 说明 |
|--------|-----------|------|
| userId | Long | 用户 ID |
| items | List<CartItemDTO> | 购物车商品列表 |
| totalPrice | BigDecimal | 总价 |
| totalCount | Integer | 商品总数 |

#### OrderDTO

| 字段名 | Java 类型 | 说明 |
|--------|-----------|------|
| id | String | 订单号 |
| userId | Long | 用户 ID |
| status | String | 订单状态 |
| totalAmount | BigDecimal | 订单金额 |
| address | String | 收货地址 |
| phone | String | 联系电话 |
| remark | String | 备注 |
| items | List<OrderItemDTO> | 订单商品列表 |
| createdAt | String | 创建时间 |

### 数据库表结构

```sql
CREATE TABLE `t_user` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `username` VARCHAR(50) NOT NULL COMMENT '用户名',
    `email` VARCHAR(100) NOT NULL UNIQUE COMMENT '用户邮箱',
    `password` VARCHAR(255) NOT NULL COMMENT '加密后的密码',
    `role` VARCHAR(20) NOT NULL DEFAULT 'USER' COMMENT '用户角色',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    INDEX `idx_email` (`email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

CREATE TABLE `t_category` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name` VARCHAR(50) NOT NULL UNIQUE COMMENT '分类名称',
    `description` VARCHAR(200) COMMENT '分类描述',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    INDEX `idx_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品分类表';

CREATE TABLE `t_product` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name` VARCHAR(200) NOT NULL COMMENT '商品名称',
    `description` TEXT COMMENT '商品描述',
    `price` DECIMAL(10,2) NOT NULL COMMENT '商品价格',
    `stock` INT NOT NULL DEFAULT 0 COMMENT '库存数量',
    `category_id` BIGINT COMMENT '分类ID',
    `images` TEXT COMMENT '图片路径(JSON数组)',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    INDEX `idx_category_id` (`category_id`),
    INDEX `idx_name` (`name`),
    FOREIGN KEY (`category_id`) REFERENCES `t_category`(`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品表';

CREATE TABLE `t_cart_item` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `product_id` BIGINT NOT NULL COMMENT '商品ID',
    `quantity` INT NOT NULL DEFAULT 1 COMMENT '数量',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_product` (`user_id`, `product_id`),
    FOREIGN KEY (`user_id`) REFERENCES `t_user`(`id`),
    FOREIGN KEY (`product_id`) REFERENCES `t_product`(`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='购物车表';

CREATE TABLE `t_order` (
    `id` VARCHAR(32) NOT NULL COMMENT '订单号',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `status` VARCHAR(20) NOT NULL COMMENT '订单状态',
    `total_amount` DECIMAL(12,2) NOT NULL COMMENT '订单总金额',
    `address` VARCHAR(500) NOT NULL COMMENT '收货地址',
    `phone` VARCHAR(20) NOT NULL COMMENT '联系电话',
    `remark` VARCHAR(500) COMMENT '备注',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_status` (`status`),
    FOREIGN KEY (`user_id`) REFERENCES `t_user`(`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表';

CREATE TABLE `t_order_item` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `order_id` VARCHAR(32) NOT NULL COMMENT '订单号',
    `product_id` BIGINT NOT NULL COMMENT '商品ID',
    `product_name` VARCHAR(200) NOT NULL COMMENT '商品名称',
    `price` DECIMAL(10,2) NOT NULL COMMENT '商品价格',
    `quantity` INT NOT NULL COMMENT '数量',
    PRIMARY KEY (`id`),
    INDEX `idx_order_id` (`order_id`),
    FOREIGN KEY (`order_id`) REFERENCES `t_order`(`id`),
    FOREIGN KEY (`product_id`) REFERENCES `t_product`(`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单项表';
```

---

## 五、技术要求

本章规定电商购物平台在总体架构、前后端实现、数据存储、安全防护及部署运行等方面的技术标准，与本文档前述架构设计、接口定义及数据模型保持一致，可直接用于课程设计或毕业设计报告。

### （一）总体技术要求

1. 系统采用 **B/S（浏览器/服务器）** 架构，用户通过主流浏览器（Chrome、Edge、Firefox 等）访问，无需安装客户端，支持 PC 端跨终端使用。
2. 整体遵循**分层架构**设计：表现层（前端页面）、业务逻辑层（Service）、数据访问层（Repository/DAO），实体层（Domain/Entity）独立建模，模块解耦、职责清晰，便于维护与二次开发。
3. 前后端通过 **RESTful API** 进行数据交互，接口路径统一以 `/api/v1` 为前缀，请求与响应格式规范一致（`ApiResponse` 统一封装）。
4. 代码规范统一：Java 命名遵循驼峰规则，包路径按 `controller / service / domain / repository / config / common / exception` 分层；关键业务逻辑补充必要注释，项目目录结构清晰，具备良好的可读性与可维护性。
5. 系统响应及时：正常负载下接口响应时间 ≤ 200ms，P99 ≤ 500ms；页面常规操作响应时间 ≤ 1 秒；支持约 1000 并发用户的基础业务访问。
6. 多角色权限严格隔离：**普通用户（USER）**、**商家（MERCHANT）**、**平台管理员（ADMIN）** 三类角色相互独立，各角色仅可访问授权范围内的功能模块，禁止越权操作。

### （二）前端技术要求

1. 页面基于 **HTML + CSS + JavaScript** 搭建基础布局与交互，页面布局自适应，兼容 PC 端主流分辨率（1920×1080、1366×768 等）。
2. 采用 **Vue.js** 框架实现数据渲染、组件化开发与页面路由跳转，通过 Axios 调用后端 REST 接口，提升交互体验与开发效率。
3. 实现以下基础交互功能：
   - 商品列表浏览、关键词搜索、分类筛选；
   - 分页加载（商品、订单等列表）；
   - 购物车商品数量动态计算与总价实时更新；
   - 注册/登录、下单等表单的客户端校验；
   - 操作成功/失败的弹窗或消息提示。
4. 表单输入须进行前端校验：对用户名、邮箱、手机号、密码、收货地址等字段进行格式与长度合法性判断，校验不通过时禁止提交，减少无效请求。
5. 登录态管理：登录成功后将 JWT Token 存储于本地（如 `localStorage` 或 `sessionStorage`），后续请求在 `Authorization` 请求头中携带 `Bearer {token}`。
6. 页面样式统一：导航栏、按钮、表单、弹窗、列表等 UI 组件风格一致，界面简洁、层次清晰，符合电商平台用户使用习惯。

### （三）后端技术要求

1. 后端基于 **Spring Boot 3.2.x** 框架开发，集成 Spring MVC、Spring Data JPA、Spring Security，简化配置，快速搭建 REST 服务。
2. 采用 **MVC + 四层架构** 分层设计，职责划分明确：

   | 层级 | 包路径 | 职责 |
   |------|--------|------|
   | Controller（控制层） | `controller` | 接收 HTTP 请求、参数校验、调用 Service、返回统一响应 |
   | Service（业务层） | `service` | 封装核心业务逻辑，处理事务边界，禁止跨层直接访问 Repository 以外的持久化组件 |
   | Domain（实体层） | `domain` | 定义业务实体及 JPA 映射关系 |
   | Repository（数据访问层） | `repository` | 基于 Spring Data JPA 实现数据持久化与查询 |

3. 提供标准 **RESTful** 风格接口，覆盖用户认证、商品管理、分类管理、购物车、订单、收货地址等核心模块；接口参数使用 `@Valid` 校验，返回体统一为 `ApiResponse<T>` 格式。
4. 核心业务逻辑独立封装，包括但不限于：
   - 用户注册、登录与 JWT 签发；
   - 商品 CRUD、关键词搜索、逻辑删除；
   - 购物车增删改查；
   - 订单创建、库存扣减、购物车清空、订单支付状态流转；
   - 收货地址管理与默认地址设置。
5. 身份认证采用 **JWT（JSON Web Token）** 无状态方案：登录/注册接口公开访问，其余业务接口须携带有效 Token；管理员接口通过 `@PreAuthorize("hasRole('ADMIN')")` 进行角色鉴权。
6. 统一异常处理：通过 `GlobalExceptionHandler` 全局捕获 `BusinessException`、`ResourceNotFoundException`、参数校验异常及系统异常，向客户端返回友好错误提示，禁止原始堆栈信息外露。
7. 使用 **SpringDoc OpenAPI** 自动生成接口文档，开发阶段可通过 Swagger UI（`/swagger-ui.html`）进行接口调试与联调。
8. 引入 **Redis 7.x** 作为缓存与会话辅助存储，用于购物车热点数据缓存及高频查询加速（与 MySQL 持久化存储配合使用）。
9. 关键业务操作（下单、扣库存、清空购物车）须在同一事务（`@Transactional`）内完成，保证数据一致性；库存扣减须校验可用库存，防止超卖。

### （四）数据库要求

1. 采用 **MySQL 8.0+** 关系型数据库存储全部业务数据（兼容 MySQL 5.7 及以上版本），字符集统一为 `utf8mb4`，存储引擎为 `InnoDB`。
2. 数据表设计遵循本文档「数据模型」章节定义，核心表包括：`t_user`（用户）、`t_category`（分类）、`t_product`（商品）、`t_cart_item`（购物车）、`t_order`（订单）、`t_order_item`（订单项）等，字段命名采用下划线风格，与实体类驼峰映射对应。
3. 每张表须定义主键；存在关联关系的表须建立外键约束；针对高频查询字段（如 `email`、`category_id`、`user_id`、`status`）建立索引，提升查询效率。
4. 表结构设计遵循数据库三大范式，减少数据冗余；订单商品信息采用**快照存储**（记录下单时的商品名称与价格），避免历史订单受商品信息变更影响。
5. 核心业务（下单、扣库存、修改订单状态）须通过数据库事务保证原子性与一致性，避免脏数据、超卖及状态不一致问题；商品库存字段建议配合乐观锁（`@Version`）使用。
6. 逻辑删除：用户、商品、分类等实体支持 `deleted` 标志位软删除，查询时默认过滤已删除记录。
7. 数据须持久化存储，系统正常重启后业务数据不丢失；生产环境须定期备份数据库，具备基础的数据恢复条件。
8. 开发/演示环境可使用 H2 内存数据库快速启动；生产环境切换为 MySQL，通过 `application-prod.yml` 配置数据源。

### （五）安全要求

1. 用户密码须**加密存储**，禁止明文保存；采用 **BCrypt** 哈希算法处理登录密码，禁止在日志、接口响应中输出密码原文。
2. 实现基于 JWT 的登录身份鉴权：未登录用户禁止访问购物车、订单、个人中心、收货地址等需认证接口；Token 须设置合理过期时间（默认 24 小时）。
3. 多角色权限控制：
   - **普通用户（USER）**：浏览商品、管理购物车、下单支付、管理收货地址；
   - **商家（MERCHANT）**：商家注册与登录（独立认证入口）；
   - **平台管理员（ADMIN）**：商品管理、分类管理、优惠券/轮播图管理、售后审核、商家审核等后台功能。
4. 所有用户输入须经服务端参数校验（`javax.validation` / `jakarta.validation` 注解），使用 JPA 参数化查询防范 **SQL 注入**；前端输出须转义特殊字符，防范 **XSS 跨站脚本**攻击。
5. 敏感写操作接口（商品创建/修改/删除、分类管理、优惠券管理等）须限制为管理员角色，禁止匿名或普通用户越权调用。
6. 对重复提交、异常高频请求做基础防护：关键写接口结合业务幂等校验，必要时可引入接口限流策略。
7. 生产环境 JWT 密钥（`jwt.secret`）须通过环境变量或配置中心注入，禁止使用硬编码默认密钥。

### （六）部署与运行要求

1. 项目可在 **Windows 10/11** 及主流 Linux 系统下部署运行，依赖环境配置简单，满足课程设计演示与本地开发需求。
2. 运行环境要求：

   | 组件 | 版本要求 | 说明 |
   |------|----------|------|
   | JDK | 17+（推荐）/ 8+ | 后端编译与运行 |
   | Maven | 3.6+ | 项目构建 |
   | MySQL | 8.0+ | 生产数据库 |
   | Redis | 7.x | 缓存服务（可选，开发阶段可降级） |
   | Node.js | 16+ | 前端构建（Vue 项目） |

3. 后端服务使用 Spring Boot 内置 **Tomcat** 容器，默认端口 **8081**（可通过 `application.yml` 修改），启动前须确认端口未被占用。
4. 部署启动顺序：
   1. 启动 MySQL 数据库，创建库表（或依赖 JPA `ddl-auto` 自动建表）；
   2. 启动 Redis 服务（若启用缓存）；
   3. 启动后端 Spring Boot 应用（`mvn spring-boot:run` 或运行打包后的 JAR）；
   4. 启动前端开发服务（`npm run dev`）或部署静态资源至 Web 服务器。
5. 支持**本地单机部署**，前后端可分离启动；后端提供 Swagger 文档页面，便于接口联调与答辩演示。
6. 项目构建命令：`mvn clean package` 生成可执行 JAR；测试命令：`mvn test`；质量门禁：`mvn clean verify -Pharness-new`（含 Checkstyle、SpotBugs、JaCoCo 覆盖率 ≥ 80%）。
7. 系统须记录关键操作日志（用户登录、订单创建、支付状态变更、异常信息），日志级别可通过 `application.yml` 配置，便于问题排查。

### （七）扩展要求（可选）

1. 预留标准接口扩展位置，可后期对接第三方支付（微信/支付宝）、物流查询、短信通知等外部服务，不影响现有核心业务逻辑。
2. 商品列表、订单列表、用户列表、售后列表等大数据量场景均须实现**分页查询**（`Pageable`），前端配合分页组件展示。
3. 优惠券核销、商品评价、售后申请、商家入驻审核等增值功能可按模块渐进式扩展，保持与现有四层架构一致。
4. 可引入消息队列（如 RabbitMQ）实现订单异步通知；可引入 Elasticsearch 提升商品全文检索能力（作为性能优化方向，非本期必选项）。

---

## 技术选型

| 技术 | 版本 | 用途 | 选择理由 |
|------|------|------|----------|
| Spring Boot | 3.2.x | 应用框架 | 社区成熟，生态完善，便于快速构建 RESTful 服务 |
| Spring Security | 6.2.x | 安全框架 | 提供 JWT 认证、角色授权等功能 |
| Spring Data JPA | 3.2.x | 数据访问层 | 简化 CRUD 操作，支持分页和自定义查询 |
| MySQL | 8.0+ | 数据库 | 稳定可靠，社区活跃，适合电商场景 |
| Redis | 7.x | 缓存 | 用于购物车存储和热点数据缓存 |
| JWT | 0.12.x | 身份认证 | 无状态认证，便于水平扩展 |
| MapStruct | 1.5.x | DTO 映射 | 编译期生成映射代码，性能优于反射 |
| Lombok | 1.18.x | 代码简化 | 减少样板代码 |
| SpringDoc OpenAPI | 2.3.x | API 文档 | 自动生成 OpenAPI 文档 |

---

## 风险与注意事项

### 技术风险

| 风险 | 影响程度 | 概率 | 应对策略 |
|------|----------|------|----------|
| 高并发下单导致库存超卖 | 高 | 中 | 使用乐观锁或数据库事务保证库存一致性 |
| Redis 缓存击穿 | 中 | 中 | 实现热点数据预热，添加本地缓存 |
| JWT Token 泄露 | 高 | 低 | 设置合理过期时间，实现 Token 黑名单机制 |

### 注意事项

1. **并发安全**：库存扣减使用乐观锁（`@Version`），防止超卖
2. **事务边界**：订单创建需包含库存扣减、订单保存、购物车清空，使用 `@Transactional`
3. **数据一致性**：订单商品信息需做快照保存，避免商品价格变动影响历史订单
4. **密码安全**：使用 BCrypt 加密，禁止明文存储和传输

---

## 测试策略

| 测试类型 | 测试类 | 测试框架 | 覆盖场景 |
|----------|--------|----------|----------|
| Service 单元测试 | `UserServiceTest` | Mockito | 用户注册、登录、认证 |
| Service 单元测试 | `ProductServiceTest` | Mockito | 商品 CRUD、搜索 |
| Service 单元测试 | `CartServiceTest` | Mockito | 购物车操作 |
| Service 单元测试 | `OrderServiceTest` | Mockito | 订单创建、支付 |
| Controller 切片测试 | `AuthControllerTest` | @WebMvcTest | 注册登录接口校验 |
| Controller 切片测试 | `ProductControllerTest` | @WebMvcTest | 商品接口参数校验 |
| Repository 切片测试 | `ProductRepositoryTest` | @DataJpaTest | 商品查询方法 |
| 集成测试 | `OrderIntegrationTest` | @SpringBootTest | 订单创建全流程 |

---

## 变更记录

| 版本 | 日期 | 变更内容 | 变更人 |
|------|------|----------|--------|
| v1.0 | 2026-06-10 | 初始版本 | @developer |
| v1.1 | 2026-06-11 | 新增「五、技术要求」章节（总体/前端/后端/数据库/安全/部署与扩展） | @developer |