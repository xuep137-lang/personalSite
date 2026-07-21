# 个人网站设计文档

## 概述

### 定位

作品集优先的个人网站。以展示往期项目为核心，博客写作和用户互动为辅助功能。

### 技术栈

| 层级 | 选型 |
|------|------|
| 后端框架 | Spring Boot 3 + JDK 17 |
| ORM | MyBatis-Plus |
| 安全 | Spring Security + JWT（双 token） |
| 数据库 | MySQL 8.0 |
| 缓存 | Redis 7 |
| 文件存储 | MinIO（S3 兼容，后期可迁阿里云 OSS） |
| 前端框架 | Vue 3 + Vite |
| 状态管理 | Pinia |
| 路由 | Vue Router 4 |
| 富文本编辑器 | Tiptap 或 Quill（实现时确定） |
| UI 组件库 | Element Plus 或 Naive UI（实现时确定） |
| 网关 | Nginx |
| 容器编排 | Docker Compose |
| CI/CD | GitHub Actions |
| 目标部署环境 | 阿里云海外服务器 Ubuntu 22.04 |
| 本地开发 | Windows + Docker Desktop |

---

## 架构

### 整体拓扑

Monorepo + Docker Compose 架构。所有服务在 Docker 内部网络运行，Nginx 作为唯一对外入口（80/443），通过 URL 路径将请求反向代理到对应服务。

```
用户 → https://yoursite.com (Nginx :443)
         ├─ /                   → main-app:8080     (Spring Boot 主站)
         ├─ /projects/video/    → video-demo:8081   (仿B站视频管理，后期)
         └─ /projects/express/  → express-demo:8082 (快递系统，后期)
```

### Docker 容器清单

| 容器 | 镜像 | 内网端口 | 说明 |
|------|------|----------|------|
| nginx | nginx:alpine | 80, 443 | 反向代理 + 静态资源 |
| main-app | 自建 Spring Boot | 8080 | 主站后端 |
| video-demo | 自建 | 8081 | 视频管理系统（后期） |
| express-demo | 自建 | 8082 | 快递系统（后期） |
| mysql | mysql:8.0 | 3306 | 数据持久化（volume 挂载） |
| redis | redis:7-alpine | 6379 | 缓存 + Session + 验证码 |
| minio | minio/minio | 9000, 9001 | 图片/视频/文件存储 |

### 往期项目集成方式

- 每个往期项目作为独立 Docker 容器运行
- Nginx 按路径前缀 `/projects/{name}/` 路由到对应容器
- 同一域名下 Cookie 共享，为后期 SSO 提供基础
- 子项目前端需适配 base URL 前缀，后端接口加统一路径前缀
- MVP 阶段往期项目以静态展示页呈现，不做容器化集成
- 纯前端 Demo（如炫酷 UI 效果）无需新容器，Nginx 直接 serve 静态文件

---

## 数据库设计

### 设计原则

- email 设 UNIQUE 约束作为业务唯一标识，主键使用自增 BIGINT（性能 + 关联友好）
- 博客正文存 HTML（富文本编辑器输出），不存大文件二进制
- 图片/视频存 MinIO/OSS，数据库只存 URL
- 密码 bcrypt 加密存储
- 有时效性数据（验证码、JWT 黑名单、浏览量计数）存 Redis，不建表

### 表结构

**user（用户）**

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | 自增主键 |
| email | VARCHAR(128) UNIQUE | 邮箱，业务唯一标识 |
| username | VARCHAR(64) UNIQUE | 用户名 |
| password | VARCHAR(255) | bcrypt 密文 |
| avatar_url | VARCHAR(512) | 头像 URL |
| bio | VARCHAR(500) | 个人简介 |
| status | TINYINT | 0=未验证 / 1=正常 / 2=禁用 |
| created_at | DATETIME | |

**blog_post（博客文章）**

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | |
| author_id | BIGINT FK | |
| title | VARCHAR(255) | |
| content | MEDIUMTEXT | HTML 正文（最大约 16MB） |
| summary | VARCHAR(500) | 摘要，首页展示 |
| cover_url | VARCHAR(512) | 封面图 URL |
| status | TINYINT | 0=草稿 / 1=已发布 / 2=隐藏 |
| view_count | BIGINT | Redis 计数，定时回写 DB |
| created_at | DATETIME | |
| updated_at | DATETIME | |

**category（分类）**

| 字段 | 类型 |
|------|------|
| id | BIGINT PK |
| name | VARCHAR(64) |

**post_category（文章-分类关联）**

| 字段 | 类型 |
|------|------|
| post_id | FK |
| category_id | FK |

联合主键 (post_id, category_id)

**comment（评论）**

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | |
| post_id | FK | 所属文章 |
| user_id | FK | 评论者 |
| parent_id | FK / NULL | 父评论 ID（楼中楼） |
| content | TEXT | |
| created_at | DATETIME | |

**favorite（收藏）** — 联合主键 (user_id, post_id)

**user_mute（不看TA）** — 联合主键 (user_id, muted_user_id)

**private_message（私信）**

| 字段 | 类型 |
|------|------|
| id | BIGINT PK |
| from_user_id | FK |
| to_user_id | FK |
| content | TEXT |
| is_read | TINYINT |
| created_at | DATETIME |

### Redis 存储（不建表）

| Key | 用途 | TTL |
|-----|------|-----|
| verify_code:{email} | 邮箱验证码 | 5 min |
| jwt:blacklist:{token_id} | 已登出 JWT 黑名单 | 到 token 过期 |
| post:view:{post_id} | 文章浏览计数 | 永久（定时回写 DB） |
| rate_limit:{ip}:{action} | 接口限流 | 窗口期内 |

---

## 前端页面 & 路由

### 路由表

| 路径 | 页面 | 认证要求 |
|------|------|----------|
| / | HomePage 首页 | 无 |
| /blog/:id | BlogDetailPage 博客详情 | 无 |
| /editor | BlogEditorPage 写博客 | 需登录 |
| /editor/:id | BlogEditorPage 编辑博客 | 需登录（+作者校验） |
| /user/:id | UserProfilePage 个人主页 | 无 |
| /login | LoginPage | 无 |
| /register | RegisterPage | 无 |
| /messages | MessagesPage 私信 | 需登录 |
| /settings | SettingsPage 个人设置 | 需登录 |
| /projects | ProjectsPage 往期项目陈列 | 无 |

### 全局组件

- **TopBar**：fixed 顶部栏，所有页面共享。未登录显示"登录/注册"，已登录显示头像下拉菜单（个人主页、私信、设置、退出）和"写博客"按钮
- **App.vue** 作为全局布局壳，包裹 TopBar + router-view

### 首页布局

- 左侧/中间：博客文章列表（分页/无限滚动）
- 右侧：个人信息卡片 + 热门推荐 + 友情链接
- 不展开项目链接栏，仅保留入口卡片引导至 `/projects` 页

---

## API 设计

所有主站 API 前缀 `/api/`。JWT 通过 `Authorization: Bearer <token>` 头传递。

### 认证（9 个端点）

| 方法 | 路径 | 说明 | 认证 |
|------|------|------|------|
| POST | /api/auth/register | 注册 | - |
| POST | /api/auth/send-code | 发送邮箱验证码 | - |
| POST | /api/auth/verify-email | 验证邮箱激活账号 | - |
| POST | /api/auth/login | 登录返回 JWT | - |
| POST | /api/auth/logout | 登出（JWT 黑名单） | ✓ |
| POST | /api/auth/refresh | 刷新 access token | ✓ |
| GET | /api/auth/sso/verify | SSO：子服务验证 token | - |
| GET | /api/auth/sso/userinfo | SSO：子服务获取用户信息 | - |
| POST | /api/auth/reset-password | 重置密码 | - |

### 博客（7 个端点）

| 方法 | 路径 | 说明 | 认证 |
|------|------|------|------|
| GET | /api/posts | 文章列表（分页+搜索） | - |
| GET | /api/posts/{id} | 文章详情 | - |
| POST | /api/posts | 创建文章 | ✓ |
| PUT | /api/posts/{id} | 更新文章 | ✓ |
| DELETE | /api/posts/{id} | 删除文章 | ✓ |
| POST | /api/upload/image | 上传图片（富文本内嵌） | ✓ |
| POST | /api/upload/video | 上传视频 | ✓ |

### 社交互动（6 个端点）

| 方法 | 路径 | 说明 | 认证 |
|------|------|------|------|
| GET | /api/posts/{id}/comments | 评论列表（树形） | - |
| POST | /api/posts/{id}/comments | 发表评论/回复 | ✓ |
| DELETE | /api/comments/{id} | 删除评论 | ✓ |
| POST | /api/favorites | 收藏/取消 | ✓ |
| POST | /api/mutes | 不看TA/取消 | ✓ |
| POST | /api/messages | 发送私信 | ✓ |

### 用户/文件（4 个端点）

| 方法 | 路径 | 说明 | 认证 |
|------|------|------|------|
| GET | /api/users/{id} | 用户公开信息 | - |
| PUT | /api/users/profile | 更新自己资料 | ✓ |
| GET | /api/users/{id}/posts | 某用户文章列表 | - |
| GET | /api/files/{key} | 获取文件（代理 MinIO） | - |

### 认证机制

- **JWT 双 Token**：Access Token 15 分钟，Refresh Token 7 天（httpOnly cookie）
- **SSO 设计**：子服务可使用统一 JWT 密钥自行验证，或回调主站 `/api/auth/sso/verify`。同域名 Cookie 共享，用户无感切换

---

## 版本规划

### v1.0 MVP

- 用户注册（用户名 + 密码 + 邮箱验证码）
- 登录/登出（JWT 双 token）
- 博客 CRUD（富文本编辑器 + 图片上传）
- 博客列表（分页 + 搜索 + 按用户筛选）
- 博客详情页（HTML 渲染 + 代码高亮）
- 评论（含楼中楼回复）
- 首页（文章列表 + 右侧信息栏）
- 个人主页（头像、简介、文章列表）
- 往期项目展示页（静态介绍 + 链接）
- Docker Compose 一键部署

### v2.0 后期

- 收藏文章
- "不看TA"用户静音
- 私信系统
- 个人设置页
- 文章分类/标签
- 热门排行
- 往期项目改造为可交互 Demo
- SSO 统一登录对接
- 全站搜索增强（可选 Elasticsearch）

---

## 目录结构

```
personal-site/
├── docker-compose.yml
├── docker-compose.prod.yml
├── nginx/
│   ├── nginx.conf
│   └── conf.d/
├── main-app/                    # Spring Boot 主站
│   ├── pom.xml
│   └── src/main/java/com/yoursite/
│       ├── controller/
│       ├── service/
│       ├── repository/
│       ├── entity/
│       ├── config/
│       └── dto/
├── frontend/                    # Vue 3 前端
│   ├── package.json
│   ├── vite.config.ts
│   └── src/
│       ├── router/
│       ├── views/
│       ├── components/
│       ├── stores/
│       ├── api/
│       └── assets/
├── projects/                    # 往期项目（后期）
│   ├── video-manager/
│   └── express-delivery/
└── docs/
```
