# 部署指南

## 服务器要求

- Ubuntu 22.04（阿里云轻量 2核2G 即可）
- **只需安装 Docker + Git**，不需要 Java、Node、Maven
- 域名 `fuvanin.me` 和 `pin.fuvanin.me` DNS 已解析到服务器 IP

### 安装 Docker

```bash
# 官方脚本（推荐）
curl -fsSL https://get.docker.com | bash
sudo usermod -aG docker $USER
newgrp docker

# 验证
docker --version
docker compose version
```

## 快速部署

### 1. 克隆代码

```bash
git clone <your-repo-url> /opt/personal-site
cd /opt/personal-site
```

### 2. 配置环境变量

```bash
cp .env.production .env
nano .env   # 填入真实的密码和密钥
```

### 3. 构建前端（在本地 Windows 执行）

> **不要在服务器上跑 `npm install`**，lock 文件是 Windows 平台生成的。

```bash
# 在本地 E:/ccProjects/aliyun_project 执行
cd frontend && npm run build
cd ../restful_ex/frontend && npm run build
```

构建产物在 `frontend/dist/` 和 `restful_ex/frontend/dist/`，直接纳入 git 或 scp 上传到服务器。

### 4. 申请 HTTPS 证书（首次）

```bash
# 创建 certbot 目录
mkdir -p certbot/www certbot/conf

# 启动 Nginx（仅 80 端口，用于证书验证）
docker compose -f docker-compose.prod.yml up -d nginx

# 申请证书
docker run --rm \
  -v $(pwd)/certbot/conf:/etc/letsencrypt \
  -v $(pwd)/certbot/www:/var/www/certbot \
  certbot/certbot certonly --webroot -w /var/www/certbot \
  -d fuvanin.me -d www.fuvanin.me -d pin.fuvanin.me \
  --email your-email@qq.com --agree-tos --no-eff-email

# Nginx 会自动在 7 天后尝试续期，也可手动：
# docker compose -f docker-compose.prod.yml exec nginx nginx -s reload
```

### 5. 启动全部服务

```bash
docker compose -f docker-compose.prod.yml up -d
```

### 6. 验证

```bash
# 检查容器状态
docker compose -f docker-compose.prod.yml ps

# 查看日志
docker compose -f docker-compose.prod.yml logs -f

# 浏览器访问
# https://fuvanin.me      主站
# https://pin.fuvanin.me  图片分享
```

## 更新部署

```bash
cd /opt/personal-site
git pull

# 重新构建前端
cd frontend && npm run build
cd ../restful_ex/frontend && npm run build
cd ..

# 重新构建后端并启动
docker compose -f docker-compose.prod.yml up -d --build main-app image-share
docker compose -f docker-compose.prod.yml restart nginx
```

## 数据库初始化

首次启动时 MySQL 容器会自动执行 migration，创建 `personal_site` 和 `image_share` 数据库。

手动导入数据：

```bash
docker compose -f docker-compose.prod.yml exec -T mysql mysql -uroot -p"${MYSQL_ROOT_PASSWORD}" personal_site < backup.sql
```

## SSL 证书续期

证书 90 天有效，设置 crontab 自动续期：

```bash
# 编辑 crontab
crontab -e

# 每月 1 号凌晨 3 点续期
0 3 1 * * cd /opt/personal-site && docker run --rm -v $(pwd)/certbot/conf:/etc/letsencrypt -v $(pwd)/certbot/www:/var/www/certbot certbot/certbot renew && docker compose -f docker-compose.prod.yml exec nginx nginx -s reload
```

## 服务端口

| 服务 | 内部端口 | 公网端口 | 说明 |
|------|---------|---------|------|
| Nginx | 80, 443 | 80, 443 | 唯一公网入口 |
| 主站后端 | 8080 | - | 仅内网访问 |
| 图片分享后端 | 8081 | - | 仅内网访问 |
| MySQL | 3306 | - | 仅内网访问 |
| Redis | 6379 | - | 仅内网访问 |
| MinIO | 9000, 9001 | - | 仅内网访问 |
