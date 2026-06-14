# 电商购物平台前端

基于 Vue 3 + Vite + Pinia + Vue Router + Axios 构建的课程演示商城。

## 功能

- 首页：轮播图、分类导航、热门商品
- 商品：列表（分类/搜索/排序/分页）、详情（多图、评价）
- 用户：注册登录、忘记密码、个人中心、地址、优惠券、购物车、结算、订单、评价、售后、消息
- 商家：入驻、商品 CRUD、订单发货/导出、售后处理、数据概览
- 管理后台：商品/分类/轮播图/优惠券/商家/订单/用户/售后、CSV 导出、库存预警

## 快速启动

```powershell
# 1. 后端（8081）
cd backend
mvn spring-boot:run

# 2. 前端（5173）
cd frontend
npm install
npm run dev
```

访问 http://localhost:5173

## 演示数据

启动后端后自动初始化：

| 角色 | 邮箱 | 密码 |
|------|------|------|
| 普通用户 | user@example.com | user123 |
| 管理员 | admin@example.com | admin123 |
| 商家 | merchant@example.com | merchant123 |

- 6 个分类、18 个商品、2 张轮播图、2 张优惠券
- 商品图位于 `public/demo/`（含 `generated/` 源图），与商品名称匹配

重新下载演示图：

```powershell
powershell -ExecutionPolicy Bypass -File ..\scripts\apply-verified-demo-images.ps1
```

## 构建

```powershell
npm run build
npm run preview   # http://localhost:4173
```

开发环境 API 代理：`http://localhost:8081`（见 `vite.config.js`）

## 技术栈

Vue 3 · Vue Router 4 · Pinia · Axios · Vite 6
