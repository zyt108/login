# 电商购物平台后端

基于 Spring Boot 2.7 的电商购物平台 REST API 服务。

## 环境要求

| 组件 | 版本 |
|------|------|
| JDK | 8+ |
| Maven | 3.6+ |

## 快速启动

```powershell
cd backend
mvn spring-boot:run
```

服务默认运行在 **http://localhost:8081**

- Swagger 文档：http://localhost:8081/swagger-ui.html
- H2 控制台：http://localhost:8081/h2-console（JDBC URL: `jdbc:h2:mem:testdb`）

## 预置账号

| 角色 | 邮箱 | 密码 |
|------|------|------|
| 管理员 | admin@example.com | admin123 |
| 普通用户 | user@example.com | user123 |
| 商家 | merchant@example.com | merchant123 |

启动时自动初始化演示分类、商品、轮播图、优惠券等数据（H2 `create-drop` 每次重启重建）。

演示图片位于 `frontend/public/demo/`（`generated/` 为燕麦/词汇书/中性笔源图）。重新下载：

```powershell
powershell -ExecutionPolicy Bypass -File ..\scripts\apply-verified-demo-images.ps1
```

## 生产环境配置

使用 `application-prod.yml` 启动（MySQL + Redis + JWT 环境变量）：

```powershell
$env:SPRING_PROFILES_ACTIVE="prod"
$env:DB_URL="jdbc:mysql://localhost:3306/ecommerce?useSSL=false&serverTimezone=UTC"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_password"
$env:REDIS_HOST="localhost"
$env:JWT_SECRET="your-256-bit-secret-key-here-minimum-32-chars"
mvn spring-boot:run
```

## 模拟支付流程

1. 用户下单：`POST /api/v1/orders`（订单状态 `PENDING`）
2. 发起支付：`POST /api/v1/orders/{id}/pay`，body `{"paymentMethod":"WECHAT"}` 或 `"ALIPAY"`，返回 `transactionId`
3. 确认支付：`POST /api/v1/orders/{id}/pay/confirm`，body `{"transactionId":"..."}`，订单变为 `PAID`

## Redis 配置（生产环境）

开发环境默认使用 JPA 存储购物车；生产环境启用 Redis：

```powershell
$env:SPRING_PROFILES_ACTIVE="prod"
$env:REDIS_HOST="localhost"
# cart.storage=redis 与 cache.product.enabled=true 已在 application-prod.yml 中配置
```

## 常用命令

```powershell
# 编译
mvn clean compile

# 运行测试
mvn test

# 质量门禁（Checkstyle + SpotBugs + JaCoCo ≥ 80%）
mvn clean verify -Pharness-new

# 查看覆盖率报告
start target/site/jacoco/index.html

# 打包
mvn clean package
```

## 核心模块

| 模块 | 路径 |
|------|------|
| 用户认证 | `/api/v1/auth` |
| 商品管理 | `/api/v1/products` |
| 分类管理 | `/api/v1/categories` |
| 购物车 | `/api/v1/cart` |
| 订单管理 | `/api/v1/orders` |
| 收货地址 | `/api/v1/addresses` |
| 优惠券 | `/api/v1/coupons` |
| 轮播图 | `/api/v1/banners` |
| 商品评价 | `/api/v1/reviews` |
| 售后管理 | `/api/v1/after-sales` |
| 商家管理 | `/api/v1/merchants` |

## API 调用示例

```powershell
# 登录获取 Token
$login = Invoke-RestMethod -Uri "http://localhost:8081/api/v1/auth/login" -Method POST -ContentType "application/json" -Body '{"email":"user@example.com","password":"user123"}'
$token = $login.data.token

# 查询商品列表
Invoke-RestMethod -Uri "http://localhost:8081/api/v1/products" -Method GET

# 添加购物车（需 Token）
$headers = @{ Authorization = "Bearer $token" }
Invoke-RestMethod -Uri "http://localhost:8081/api/v1/cart/items" -Method POST -ContentType "application/json" -Headers $headers -Body '{"productId":1,"quantity":1}'
```
