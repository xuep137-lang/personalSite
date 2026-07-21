# 个人网站 MVP 实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 从零搭建作品集优先的个人博客网站（Spring Boot 3 + Vue 3 + MySQL + Docker Compose），实现用户注册/登录、博客 CRUD、富文本编辑、评论、首页和个人主页。

**Architecture:** Monorepo 结构，Spring Boot 提供 REST API，Vue 3 SPA 前端，Nginx 反向代理 + 静态资源 serve，MySQL + Redis + MinIO 容器化，Docker Compose 一键部署。

**Tech Stack:** Spring Boot 3 + JDK 17, MyBatis-Plus, Spring Security + JWT, MySQL 8.0, Redis 7, MinIO, Vue 3 + Vite + Pinia + Vue Router 4, Quill (富文本), Element Plus (UI), Nginx, Docker Compose

---

## 文件结构总览

```
personal-site/
├── docker-compose.yml              # 新建 - 本地开发容器编排
├── .gitignore                      # 新建
├── nginx/
│   └── nginx.conf                  # 新建 - Nginx 反向代理 + 静态资源
├── main-app/                       # 新建 - Spring Boot 项目
│   ├── pom.xml
│   ├── Dockerfile
│   └── src/main/
│       ├── java/com/yoursite/
│       │   ├── SiteApplication.java
│       │   ├── config/
│       │   │   ├── SecurityConfig.java
│       │   │   ├── JwtAuthFilter.java
│       │   │   ├── RedisConfig.java
│       │   │   ├── MinioConfig.java
│       │   │   └── CorsConfig.java
│       │   ├── entity/
│       │   │   ├── User.java
│       │   │   ├── BlogPost.java
│       │   │   ├── Comment.java
│       │   │   └── ProjectLink.java
│       │   ├── dto/
│       │   │   ├── RegisterRequest.java
│       │   │   ├── LoginRequest.java
│       │   │   ├── LoginResponse.java
│       │   │   ├── BlogPostRequest.java
│       │   │   ├── BlogPostListResponse.java
│       │   │   ├── CommentRequest.java
│       │   │   ├── UserProfileResponse.java
│       │   │   └── ApiResponse.java
│       │   ├── mapper/
│       │   │   ├── UserMapper.java
│       │   │   ├── BlogPostMapper.java
│       │   │   ├── CommentMapper.java
│       │   │   └── ProjectLinkMapper.java
│       │   ├── service/
│       │   │   ├── AuthService.java
│       │   │   ├── BlogPostService.java
│       │   │   ├── CommentService.java
│       │   │   ├── UserService.java
│       │   │   ├── FileService.java
│       │   │   ├── EmailService.java
│       │   │   └── JwtService.java
│       │   └── controller/
│       │       ├── AuthController.java
│       │       ├── BlogPostController.java
│       │       ├── CommentController.java
│       │       ├── UserController.java
│       │       ├── FileController.java
│       │       └── ProjectLinkController.java
│       └── resources/
│           ├── application.yml
│           ├── application-prod.yml
│           └── db/
│               └── migration.sql
├── frontend/                       # 新建 - Vue 3 项目
│   ├── package.json
│   ├── vite.config.ts
│   ├── index.html
│   ├── Dockerfile
│   └── src/
│       ├── main.ts
│       ├── App.vue
│       ├── router/index.ts
│       ├── stores/
│       │   ├── auth.ts
│       │   └── blog.ts
│       ├── api/
│       │   ├── axios.ts
│       │   ├── auth.ts
│       │   ├── blog.ts
│       │   ├── comment.ts
│       │   └── user.ts
│       ├── views/
│       │   ├── HomePage.vue
│       │   ├── BlogDetailPage.vue
│       │   ├── BlogEditorPage.vue
│       │   ├── UserProfilePage.vue
│       │   ├── ProjectsPage.vue
│       │   ├── LoginPage.vue
│       │   └── RegisterPage.vue
│       ├── components/
│       │   ├── TopBar.vue
│       │   ├── BlogList.vue
│       │   ├── BlogCard.vue
│       │   ├── CommentSection.vue
│       │   ├── CommentItem.vue
│       │   └── ProjectCard.vue
│       └── assets/
│           └── main.css
└── docs/
    └── superpowers/
        ├── specs/
        │   └── 2026-07-20-personal-website-design.md
        └── plans/
            └── 2026-07-20-personal-website-plan.md
```

---

### Task 1: 项目根目录基础设施

**创建以下文件：**

- Create: `personal-site/.gitignore`
- Create: `personal-site/docker-compose.yml`
- Create: `personal-site/nginx/nginx.conf`

- [ ] **Step 1: 创建 .gitignore**

```bash
mkdir -p personal-site/nginx
```

`.gitignore`:
```
# IDE
.idea/
*.iml
.vscode/

# Maven
main-app/target/

# Node
frontend/node_modules/
frontend/dist/

# Docker
.env

# OS
.DS_Store
Thumbs.db

# Superpowers
.superpowers/

# Logs
*.log
```

- [ ] **Step 2: 创建 docker-compose.yml**

```yaml
version: '3.8'
services:
  nginx:
    image: nginx:alpine
    ports:
      - "80:80"
    volumes:
      - ./nginx/nginx.conf:/etc/nginx/nginx.conf:ro
      - ./frontend/dist:/usr/share/nginx/html:ro
    depends_on:
      - main-app
    networks:
      - site-network

  main-app:
    build: ./main-app
    ports:
      - "8080:8080"
    environment:
      - SPRING_PROFILES_ACTIVE=dev
    depends_on:
      mysql:
        condition: service_healthy
      redis:
        condition: service_started
    networks:
      - site-network

  mysql:
    image: mysql:8.0
    ports:
      - "3306:3306"
    environment:
      MYSQL_ROOT_PASSWORD: root123
      MYSQL_DATABASE: personal_site
    volumes:
      - mysql-data:/var/lib/mysql
      - ./main-app/src/main/resources/db/migration.sql:/docker-entrypoint-initdb.d/init.sql
    healthcheck:
      test: ["CMD", "mysqladmin", "ping", "-h", "localhost"]
      interval: 10s
      timeout: 5s
      retries: 5
    networks:
      - site-network

  redis:
    image: redis:7-alpine
    ports:
      - "6379:6379"
    networks:
      - site-network

  minio:
    image: minio/minio
    ports:
      - "9000:9000"
      - "9001:9001"
    environment:
      MINIO_ROOT_USER: minioadmin
      MINIO_ROOT_PASSWORD: minioadmin123
    command: server /data --console-address ":9001"
    volumes:
      - minio-data:/data
    networks:
      - site-network

volumes:
  mysql-data:
  minio-data:

networks:
  site-network:
    driver: bridge
```

- [ ] **Step 3: 创建 nginx/nginx.conf**

```nginx
events {
    worker_connections 1024;
}

http {
    include       mime.types;
    default_type  application/octet-stream;
    sendfile      on;
    keepalive_timeout 65;

    server {
        listen 80;
        server_name localhost;

        # 前端静态资源
        root /usr/share/nginx/html;
        index index.html;

        # API 反向代理到 Spring Boot
        location /api/ {
            proxy_pass http://main-app:8080;
            proxy_set_header Host $host;
            proxy_set_header X-Real-IP $remote_addr;
            proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
            proxy_set_header X-Forwarded-Proto $scheme;
        }

        # 文件代理到 Spring Boot（转发到 MinIO）
        location /files/ {
            proxy_pass http://main-app:8080;
            proxy_set_header Host $host;
        }

        # Vue SPA fallback（所有非 /api/ 非 /files/ 非静态文件 → index.html）
        location / {
            try_files $uri $uri/ /index.html;
        }
    }
}
```

- [ ] **Step 4: Commit**

```bash
cd personal-site
git init
git add .gitignore docker-compose.yml nginx/nginx.conf
git commit -m "feat: add project root infrastructure — docker-compose, nginx, gitignore"
```

---

### Task 2: Spring Boot 项目初始化

**创建：** Maven 项目结构 + pom.xml + 主启动类 + application.yml

- Create: `main-app/pom.xml`
- Create: `main-app/src/main/java/com/yoursite/SiteApplication.java`
- Create: `main-app/src/main/resources/application.yml`

- [ ] **Step 1: 创建 pom.xml**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0
         https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.2.1</version>
    </parent>

    <groupId>com.yoursite</groupId>
    <artifactId>personal-site</artifactId>
    <version>1.0.0</version>
    <name>personal-site</name>

    <properties>
        <java.version>17</java.version>
        <mybatis-plus.version>3.5.5</mybatis-plus.version>
        <jjwt.version>0.12.3</jjwt.version>
    </properties>

    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-security</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-validation</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-mail</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-redis</artifactId>
        </dependency>

        <dependency>
            <groupId>com.baomidou</groupId>
            <artifactId>mybatis-plus-spring-boot3-starter</artifactId>
            <version>${mybatis-plus.version}</version>
        </dependency>
        <dependency>
            <groupId>com.mysql</groupId>
            <artifactId>mysql-connector-j</artifactId>
            <scope>runtime</scope>
        </dependency>

        <dependency>
            <groupId>io.jsonwebtoken</groupId>
            <artifactId>jjwt-api</artifactId>
            <version>${jjwt.version}</version>
        </dependency>
        <dependency>
            <groupId>io.jsonwebtoken</groupId>
            <artifactId>jjwt-impl</artifactId>
            <version>${jjwt.version}</version>
            <scope>runtime</scope>
        </dependency>
        <dependency>
            <groupId>io.jsonwebtoken</groupId>
            <artifactId>jjwt-jackson</artifactId>
            <version>${jjwt.version}</version>
            <scope>runtime</scope>
        </dependency>

        <dependency>
            <groupId>io.minio</groupId>
            <artifactId>minio</artifactId>
            <version>8.5.7</version>
        </dependency>

        <dependency>
            <groupId>org.projectlombok</groupId>
            <artifactId>lombok</artifactId>
            <optional>true</optional>
        </dependency>

        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
                <configuration>
                    <excludes>
                        <exclude>
                            <groupId>org.projectlombok</groupId>
                            <artifactId>lombok</artifactId>
                        </exclude>
                    </excludes>
                </configuration>
            </plugin>
        </plugins>
    </build>
</project>
```

- [ ] **Step 2: 创建主启动类**

`main-app/src/main/java/com/yoursite/SiteApplication.java`:
```java
package com.yoursite;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class SiteApplication {
    public static void main(String[] args) {
        SpringApplication.run(SiteApplication.class, args);
    }
}
```

- [ ] **Step 3: 创建 application.yml**

`main-app/src/main/resources/application.yml`:
```yaml
server:
  port: 8080

spring:
  datasource:
    url: jdbc:mysql://mysql:3306/personal_site?useUnicode=true&characterEncoding=utf-8&serverTimezone=Asia/Shanghai
    username: root
    password: root123
    driver-class-name: com.mysql.cj.jdbc.Driver

  data:
    redis:
      host: redis
      port: 6379

  mail:
    host: smtp.qq.com
    port: 587
    username: ${MAIL_USERNAME:your-email@qq.com}
    password: ${MAIL_PASSWORD:your-auth-code}
    properties:
      mail.smtp.auth: true
      mail.smtp.starttls.enable: true

  servlet:
    multipart:
      max-file-size: 50MB
      max-request-size: 50MB

mybatis-plus:
  mapper-locations: classpath*:/mapper/**/*.xml
  global-config:
    db-config:
      id-type: auto
  configuration:
    map-underscore-to-camel-case: true

minio:
  endpoint: http://minio:9000
  access-key: minioadmin
  secret-key: minioadmin123
  bucket: site-files

jwt:
  secret: ${JWT_SECRET:change-me-in-production-use-at-least-256-bits}
  access-token-expiration: 900000
  refresh-token-expiration: 604800000

site:
  upload:
    max-image-size: 10485760
```

- [ ] **Step 4: 创建 Dockerfile for main-app**

`main-app/Dockerfile`:
```dockerfile
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline
COPY src ./src
RUN mvn package -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

- [ ] **Step 5: Commit**

```bash
git add main-app/pom.xml main-app/src/main/java/com/yoursite/SiteApplication.java \
        main-app/src/main/resources/application.yml main-app/Dockerfile
git commit -m "feat: initialize Spring Boot 3 project with all dependencies"
```

---

### Task 3: 数据库迁移 SQL

- Create: `main-app/src/main/resources/db/migration.sql`

- [ ] **Step 1: 编写 SQL 迁移**

```sql
CREATE DATABASE IF NOT EXISTS personal_site DEFAULT CHARACTER SET utf8mb4;
USE personal_site;

CREATE TABLE user (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(128) NOT NULL UNIQUE,
    username VARCHAR(64) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    avatar_url VARCHAR(512) DEFAULT '',
    bio VARCHAR(500) DEFAULT '',
    status TINYINT DEFAULT 0 COMMENT '0=unverified 1=active 2=disabled',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_email (email),
    INDEX idx_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE blog_post (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    author_id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL,
    content MEDIUMTEXT,
    summary VARCHAR(500) DEFAULT '',
    cover_url VARCHAR(512) DEFAULT '',
    status TINYINT DEFAULT 0 COMMENT '0=draft 1=published 2=hidden',
    view_count BIGINT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_author (author_id),
    INDEX idx_status_created (status, created_at),
    FOREIGN KEY (author_id) REFERENCES user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE comment (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    post_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    parent_id BIGINT DEFAULT NULL,
    content TEXT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_post (post_id),
    INDEX idx_parent (parent_id),
    FOREIGN KEY (post_id) REFERENCES blog_post(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES user(id),
    FOREIGN KEY (parent_id) REFERENCES comment(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE project_link (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(500) DEFAULT '',
    url VARCHAR(512) NOT NULL,
    icon_url VARCHAR(512) DEFAULT '',
    is_external TINYINT DEFAULT 0 COMMENT '0=internal route 1=external link',
    sort_order INT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

- [ ] **Step 2: Commit**

```bash
git add main-app/src/main/resources/db/migration.sql
git commit -m "feat: add database migration SQL — user, blog_post, comment, project_link tables"
```

---

### Task 4: Spring Boot Entity 层

- Create: `main-app/src/main/java/com/yoursite/entity/User.java`
- Create: `main-app/src/main/java/com/yoursite/entity/BlogPost.java`
- Create: `main-app/src/main/java/com/yoursite/entity/Comment.java`
- Create: `main-app/src/main/java/com/yoursite/entity/ProjectLink.java`

- [ ] **Step 1: 创建 User entity**

```java
package com.yoursite.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("user")
public class User {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String email;
    private String username;
    private String password;
    private String avatarUrl;
    private String bio;
    private Integer status;
    private LocalDateTime createdAt;
}
```

- [ ] **Step 2: 创建 BlogPost entity**

```java
package com.yoursite.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("blog_post")
public class BlogPost {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long authorId;
    private String title;
    private String content;
    private String summary;
    private String coverUrl;
    private Integer status;
    private Long viewCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
```

- [ ] **Step 3: 创建 Comment entity**

```java
package com.yoursite.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("comment")
public class Comment {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long postId;
    private Long userId;
    private Long parentId;
    private String content;
    private LocalDateTime createdAt;
}
```

- [ ] **Step 4: 创建 ProjectLink entity**

```java
package com.yoursite.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("project_link")
public class ProjectLink {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private String description;
    private String url;
    private String iconUrl;
    private Integer isExternal;
    private Integer sortOrder;
    private LocalDateTime createdAt;
}
```

- [ ] **Step 5: Commit**

```bash
git add main-app/src/main/java/com/yoursite/entity/
git commit -m "feat: add JPA entities — User, BlogPost, Comment, ProjectLink"
```

---

### Task 5: MyBatis-Plus Mapper 层

- Create: `main-app/src/main/java/com/yoursite/mapper/UserMapper.java`
- Create: `main-app/src/main/java/com/yoursite/mapper/BlogPostMapper.java`
- Create: `main-app/src/main/java/com/yoursite/mapper/CommentMapper.java`
- Create: `main-app/src/main/java/com/yoursite/mapper/ProjectLinkMapper.java`

- [ ] **Step 1: 创建所有 Mapper**

`UserMapper.java`:
```java
package com.yoursite.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yoursite.entity.User;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper extends BaseMapper<User> {
}
```

`BlogPostMapper.java`:
```java
package com.yoursite.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yoursite.entity.BlogPost;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface BlogPostMapper extends BaseMapper<BlogPost> {

        @Select("SELECT bp.* FROM blog_post bp WHERE bp.status = 1 " +
            "ORDER BY bp.created_at DESC")
    IPage<BlogPost> findPublished(Page<BlogPost> page);
}
```

`CommentMapper.java`:
```java
package com.yoursite.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yoursite.entity.Comment;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CommentMapper extends BaseMapper<Comment> {
}
```

`ProjectLinkMapper.java`:
```java
package com.yoursite.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yoursite.entity.ProjectLink;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ProjectLinkMapper extends BaseMapper<ProjectLink> {
}
```

- [ ] **Step 2: 配置 MyBatis-Plus 分页插件**

`main-app/src/main/java/com/yoursite/config/MybatisPlusConfig.java`:
```java
package com.yoursite.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MybatisPlusConfig {
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        return interceptor;
    }
}
```

- [ ] **Step 3: Commit**

```bash
git add main-app/src/main/java/com/yoursite/mapper/ \
        main-app/src/main/java/com/yoursite/config/MybatisPlusConfig.java
git commit -m "feat: add MyBatis-Plus mappers with pagination and mute filter"
```

---

### Task 6: DTO 层

- Create: DTO 文件

- [ ] **Step 1: 创建所有 DTO**

`dto/ApiResponse.java`:
```java
package com.yoursite.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor(staticName = "of")
public class ApiResponse<T> {
    private int code;
    private String message;
    private T data;

    public static <T> ApiResponse<T> success(T data) {
        return ApiResponse.of(200, "ok", data);
    }

    public static <T> ApiResponse<T> error(int code, String message) {
        return ApiResponse.of(code, message, null);
    }
}
```

`dto/RegisterRequest.java`:
```java
package com.yoursite.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegisterRequest {
    @NotBlank @Size(min = 2, max = 64)
    private String username;
    @NotBlank @Email
    private String email;
    @NotBlank @Size(min = 6, max = 128)
    private String password;
    @NotBlank
    private String verifyCode;
}
```

`dto/LoginRequest.java`:
```java
package com.yoursite.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginRequest {
    @NotBlank
    private String account;
    @NotBlank
    private String password;
}
```

`dto/LoginResponse.java`:
```java
package com.yoursite.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class LoginResponse {
    private String accessToken;
    private Long userId;
    private String username;
    private String avatarUrl;
}
```

`dto/BlogPostRequest.java`:
```java
package com.yoursite.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class BlogPostRequest {
    @NotBlank @Size(min = 1, max = 255)
    private String title;
    private String content;
    @Size(max = 500)
    private String summary;
    private String coverUrl;
    private Integer status;
}
```

`dto/BlogPostListResponse.java`:
```java
package com.yoursite.dto;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Builder
public class BlogPostListResponse {
    private Long id;
    private String title;
    private String summary;
    private String coverUrl;
    private String authorName;
    private Long authorId;
    private String authorAvatar;
    private Long viewCount;
    private Integer commentCount;
    private LocalDateTime createdAt;
}
```

`dto/CommentRequest.java`:
```java
package com.yoursite.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CommentRequest {
    private Long parentId;
    @NotBlank
    private String content;
}
```

`dto/UserProfileResponse.java`:
```java
package com.yoursite.dto;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Builder
public class UserProfileResponse {
    private Long id;
    private String username;
    private String email;
    private String avatarUrl;
    private String bio;
    private Long postCount;
    private LocalDateTime createdAt;
}
```

- [ ] **Step 2: Commit**

```bash
git add main-app/src/main/java/com/yoursite/dto/
git commit -m "feat: add DTOs — request/response objects for all API endpoints"
```

---

### Task 7: JWT 与 Redis 配置

- Create: `main-app/src/main/java/com/yoursite/service/JwtService.java`
- Create: `main-app/src/main/java/com/yoursite/config/RedisConfig.java`

- [ ] **Step 1: 创建 JwtService**

```java
package com.yoursite.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class JwtService {

    private final SecretKey key;
    private final long accessExpiration;
    private final long refreshExpiration;
    private final StringRedisTemplate redisTemplate;

    public JwtService(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.access-token-expiration}") long accessExpiration,
            @Value("${jwt.refresh-token-expiration}") long refreshExpiration,
            StringRedisTemplate redisTemplate) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessExpiration = accessExpiration;
        this.refreshExpiration = refreshExpiration;
        this.redisTemplate = redisTemplate;
    }

    public String generateAccessToken(Long userId, String username) {
        String tokenId = UUID.randomUUID().toString();
        Date now = new Date();
        return Jwts.builder()
                .id(tokenId)
                .subject(String.valueOf(userId))
                .claim("username", username)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + accessExpiration))
                .signWith(key)
                .compact();
    }

    public String generateRefreshToken(Long userId) {
        String tokenId = UUID.randomUUID().toString();
        Date now = new Date();
        String token = Jwts.builder()
                .id(tokenId)
                .subject(String.valueOf(userId))
                .issuedAt(now)
                .expiration(new Date(now.getTime() + refreshExpiration))
                .signWith(key)
                .compact();
        redisTemplate.opsForValue().set(
                "refresh:" + userId, tokenId, refreshExpiration, TimeUnit.MILLISECONDS);
        return token;
    }

    public Claims parseToken(String token) {
        return Jwts.parser().verifyWith(key).build()
                .parseSignedClaims(token).getPayload();
    }

    public boolean isTokenBlacklisted(String tokenId) {
        return Boolean.TRUE.equals(redisTemplate.hasKey("jwt:blacklist:" + tokenId));
    }

    public void blacklistToken(String tokenId, long expirationTime) {
        long ttl = expirationTime - System.currentTimeMillis();
        if (ttl > 0) {
            redisTemplate.opsForValue().set(
                    "jwt:blacklist:" + tokenId, "1", ttl, TimeUnit.MILLISECONDS);
        }
    }

    public boolean validateRefreshToken(Long userId, String tokenId) {
        String stored = redisTemplate.opsForValue().get("refresh:" + userId);
        return tokenId.equals(stored);
    }

    public void revokeRefreshToken(Long userId) {
        redisTemplate.delete("refresh:" + userId);
    }
}
```

- [ ] **Step 2: 创建 RedisConfig**

```java
package com.yoursite.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.serializer.StringRedisSerializer;

@Configuration
public class RedisConfig {
    @Bean
    public StringRedisTemplate stringRedisTemplate(RedisConnectionFactory factory) {
        StringRedisTemplate template = new StringRedisTemplate();
        template.setConnectionFactory(factory);
        template.setKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(new StringRedisSerializer());
        return template;
    }
}
```

- [ ] **Step 3: Commit**

```bash
git add main-app/src/main/java/com/yoursite/service/JwtService.java \
        main-app/src/main/java/com/yoursite/config/RedisConfig.java
git commit -m "feat: add JWT service (dual token) and Redis configuration"
```

---

### Task 8: Spring Security 配置

- Create: `main-app/src/main/java/com/yoursite/config/SecurityConfig.java`
- Create: `main-app/src/main/java/com/yoursite/config/JwtAuthFilter.java`
- Create: `main-app/src/main/java/com/yoursite/config/CorsConfig.java`

- [ ] **Step 1: 创建 JwtAuthFilter**

```java
package com.yoursite.config;

import com.yoursite.service.JwtService;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    public JwtAuthFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);
            try {
                Claims claims = jwtService.parseToken(token);
                if (!jwtService.isTokenBlacklisted(claims.getId())) {
                    Long userId = Long.valueOf(claims.getSubject());
                    UsernamePasswordAuthenticationToken auth =
                            new UsernamePasswordAuthenticationToken(
                                    userId, null, Collections.emptyList());
                    auth.setDetails(claims);
                    SecurityContextHolder.getContext().setAuthentication(auth);
                }
            } catch (Exception ignored) {
            }
        }
        chain.doFilter(request, response);
    }
}
```

- [ ] **Step 2: 创建 SecurityConfig**

```java
package com.yoursite.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;

    public SecurityConfig(JwtAuthFilter jwtAuthFilter) {
        this.jwtAuthFilter = jwtAuthFilter;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.POST,
                        "/api/auth/register",
                        "/api/auth/login",
                        "/api/auth/send-code",
                        "/api/auth/verify-email",
                        "/api/auth/reset-password").permitAll()
                .requestMatchers(HttpMethod.GET,
                        "/api/posts/**",
                        "/api/users/**",
                        "/api/files/**",
                        "/api/projects/**",
                        "/api/auth/sso/**").permitAll()
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
```

- [ ] **Step 3: 创建 CorsConfig**

```java
package com.yoursite.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

import java.util.Arrays;

@Configuration
public class CorsConfig {
    @Bean
    public CorsFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(Arrays.asList("*"));
        config.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(Arrays.asList("*"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return new CorsFilter(source);
    }
}
```

- [ ] **Step 4: Commit**

```bash
git add main-app/src/main/java/com/yoursite/config/SecurityConfig.java \
        main-app/src/main/java/com/yoursite/config/JwtAuthFilter.java \
        main-app/src/main/java/com/yoursite/config/CorsConfig.java
git commit -m "feat: add Spring Security config — JWT filter, stateless sessions, CORS"
```

---

### Task 9: Email 服务

- Create: `main-app/src/main/java/com/yoursite/service/EmailService.java`

- [ ] **Step 1: 创建 EmailService**

```java
package com.yoursite.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.Random;
import java.util.concurrent.TimeUnit;

@Service
public class EmailService {

    private final JavaMailSender mailSender;
    private final StringRedisTemplate redisTemplate;
    private final Random random = new Random();

    @Value("${spring.mail.username}")
    private String from;

    public EmailService(JavaMailSender mailSender, StringRedisTemplate redisTemplate) {
        this.mailSender = mailSender;
        this.redisTemplate = redisTemplate;
    }

    public void sendVerifyCode(String toEmail) {
        String code = String.format("%06d", random.nextInt(1000000));
        redisTemplate.opsForValue().set("verify_code:" + toEmail, code, 5, TimeUnit.MINUTES);

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(toEmail);
        message.setSubject("邮箱验证码 - 个人博客");
        message.setText("您的验证码是：" + code + "，有效期 5 分钟。");
        mailSender.send(message);
    }

    public boolean verifyCode(String email, String code) {
        String stored = redisTemplate.opsForValue().get("verify_code:" + email);
        return code.equals(stored);
    }
}
```

- [ ] **Step 2: Commit**

```bash
git add main-app/src/main/java/com/yoursite/service/EmailService.java
git commit -m "feat: add email verification code service with Redis storage"
```

---

### Task 10: Auth 服务与控制器

- Create: `main-app/src/main/java/com/yoursite/service/AuthService.java`
- Create: `main-app/src/main/java/com/yoursite/controller/AuthController.java`

- [ ] **Step 1: 创建 AuthService**

```java
package com.yoursite.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yoursite.dto.LoginRequest;
import com.yoursite.dto.LoginResponse;
import com.yoursite.dto.RegisterRequest;
import com.yoursite.entity.User;
import com.yoursite.mapper.UserMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final EmailService emailService;

    public AuthService(UserMapper userMapper, PasswordEncoder passwordEncoder,
                       JwtService jwtService, EmailService emailService) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.emailService = emailService;
    }

    public void register(RegisterRequest req) {
        if (!emailService.verifyCode(req.getEmail(), req.getVerifyCode())) {
            throw new RuntimeException("验证码错误或已过期");
        }
        if (userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getEmail, req.getEmail())) > 0) {
            throw new RuntimeException("邮箱已被注册");
        }
        if (userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, req.getUsername())) > 0) {
            throw new RuntimeException("用户名已被占用");
        }
        User user = new User();
        user.setEmail(req.getEmail());
        user.setUsername(req.getUsername());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setStatus(1);
        userMapper.insert(user);
    }

    public LoginResponse login(LoginRequest req) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getEmail, req.getAccount())
                .or()
                .eq(User::getUsername, req.getAccount()));
        if (user == null || user.getStatus() != 1) {
            throw new RuntimeException("账号不存在或未激活");
        }
        if (!passwordEncoder.matches(req.getPassword(), user.getPassword())) {
            throw new RuntimeException("密码错误");
        }
        String accessToken = jwtService.generateAccessToken(user.getId(), user.getUsername());
        String refreshToken = jwtService.generateRefreshToken(user.getId());
        return new LoginResponse(accessToken, user.getId(), user.getUsername(), user.getAvatarUrl());
    }

    public String refreshAccessToken(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) throw new RuntimeException("用户不存在");
        return jwtService.generateAccessToken(user.getId(), user.getUsername());
    }

    public void logout(Long userId, String tokenId, long expirationTime) {
        jwtService.revokeRefreshToken(userId);
        jwtService.blacklistToken(tokenId, expirationTime);
    }
}
```

- [ ] **Step 2: 创建 AuthController**

```java
package com.yoursite.controller;

import com.yoursite.dto.*;
import com.yoursite.service.AuthService;
import com.yoursite.service.EmailService;
import com.yoursite.service.JwtService;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final EmailService emailService;
    private final JwtService jwtService;

    public AuthController(AuthService authService, EmailService emailService,
                          JwtService jwtService) {
        this.authService = authService;
        this.emailService = emailService;
        this.jwtService = jwtService;
    }

    @PostMapping("/register")
    public ApiResponse<Void> register(@Valid @RequestBody RegisterRequest req) {
        authService.register(req);
        return ApiResponse.success(null);
    }

    @PostMapping("/send-code")
    public ApiResponse<Void> sendCode(@RequestParam String email) {
        emailService.sendVerifyCode(email);
        return ApiResponse.success(null);
    }

    @PostMapping("/verify-email")
    public ApiResponse<Void> verifyEmail(@RequestParam String email, @RequestParam String code) {
        if (!emailService.verifyCode(email, code)) {
            return ApiResponse.error(400, "验证码错误或已过期");
        }
        return ApiResponse.success(null);
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest req,
                                             HttpServletResponse response) {
        LoginResponse result = authService.login(req);
        return ApiResponse.success(result);
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(@AuthenticationPrincipal Long userId,
                                     @RequestHeader("Authorization") String authHeader) {
        String token = authHeader.substring(7);
        Claims claims = jwtService.parseToken(token);
        authService.logout(userId, claims.getId(),
                claims.getExpiration().getTime());
        return ApiResponse.success(null);
    }

    @PostMapping("/refresh")
    public ApiResponse<LoginResponse> refresh(@AuthenticationPrincipal Long userId) {
        String accessToken = authService.refreshAccessToken(userId);
        return ApiResponse.success(new LoginResponse(
                accessToken, userId, null, null));
    }

    @GetMapping("/sso/verify")
    public ApiResponse<Long> ssoVerify(@RequestHeader("Authorization") String authHeader) {
        try {
            String token = authHeader.substring(7);
            Claims claims = jwtService.parseToken(token);
            if (jwtService.isTokenBlacklisted(claims.getId())) {
                return ApiResponse.error(401, "token invalid");
            }
            return ApiResponse.success(Long.valueOf(claims.getSubject()));
        } catch (Exception e) {
            return ApiResponse.error(401, "token invalid");
        }
    }
}
```

- [ ] **Step 3: Commit**

```bash
git add main-app/src/main/java/com/yoursite/service/AuthService.java \
        main-app/src/main/java/com/yoursite/controller/AuthController.java
git commit -m "feat: add auth service and controller — register, login, logout, refresh, SSO verify"
```

---

### Task 11: BlogPost 服务与控制器

- Create: `main-app/src/main/java/com/yoursite/service/BlogPostService.java`
- Create: `main-app/src/main/java/com/yoursite/controller/BlogPostController.java`

- [ ] **Step 1: 创建 BlogPostService**

```java
package com.yoursite.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yoursite.dto.BlogPostListResponse;
import com.yoursite.dto.BlogPostRequest;
import com.yoursite.entity.BlogPost;
import com.yoursite.entity.User;
import com.yoursite.mapper.BlogPostMapper;
import com.yoursite.mapper.CommentMapper;
import com.yoursite.mapper.UserMapper;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class BlogPostService {

    private final BlogPostMapper blogPostMapper;
    private final UserMapper userMapper;
    private final CommentMapper commentMapper;
    private final StringRedisTemplate redisTemplate;

    public BlogPostService(BlogPostMapper blogPostMapper, UserMapper userMapper,
                           CommentMapper commentMapper, StringRedisTemplate redisTemplate) {
        this.blogPostMapper = blogPostMapper;
        this.userMapper = userMapper;
        this.commentMapper = commentMapper;
        this.redisTemplate = redisTemplate;
    }

    public BlogPostListResponse toListResponse(BlogPost post) {
        User author = userMapper.selectById(post.getAuthorId());
        long commentCount = commentMapper.selectCount(
                new LambdaQueryWrapper<com.yoursite.entity.Comment>()
                        .eq(com.yoursite.entity.Comment::getPostId, post.getId()));

        long views = post.getViewCount();
        String cached = redisTemplate.opsForValue().get("post:view:" + post.getId());
        if (cached != null) {
            views += Long.parseLong(cached);
        }

        return BlogPostListResponse.builder()
                .id(post.getId())
                .title(post.getTitle())
                .summary(post.getSummary())
                .coverUrl(post.getCoverUrl())
                .authorName(author != null ? author.getUsername() : "")
                .authorId(post.getAuthorId())
                .authorAvatar(author != null ? author.getAvatarUrl() : "")
                .viewCount(views)
                .commentCount((int) commentCount)
                .createdAt(post.getCreatedAt())
                .build();
    }

    public IPage<BlogPostListResponse> listPosts(int page, int size) {
        Page<BlogPost> pageReq = new Page<>(page, size);
        IPage<BlogPost> result = blogPostMapper.findPublished(pageReq);
        return result.convert(this::toListResponse);
    }

    public IPage<BlogPostListResponse> listPostsByUser(int page, int size, Long userId) {
        Page<BlogPost> pageReq = new Page<>(page, size);
        IPage<BlogPost> result = blogPostMapper.selectPage(pageReq,
                new LambdaQueryWrapper<BlogPost>()
                        .eq(BlogPost::getAuthorId, userId)
                        .eq(BlogPost::getStatus, 1)
                        .orderByDesc(BlogPost::getCreatedAt));
        return result.convert(this::toListResponse);
    }

    public BlogPost getPost(Long id) {
        BlogPost post = blogPostMapper.selectById(id);
        if (post != null) {
            redisTemplate.opsForValue().increment("post:view:" + id);
        }
        return post;
    }

    public BlogPost createPost(BlogPostRequest req, Long authorId) {
        BlogPost post = new BlogPost();
        post.setAuthorId(authorId);
        post.setTitle(req.getTitle());
        post.setContent(req.getContent());
        post.setSummary(req.getSummary() != null ? req.getSummary() : "");
        post.setCoverUrl(req.getCoverUrl() != null ? req.getCoverUrl() : "");
        post.setStatus(req.getStatus() != null ? req.getStatus() : 1);
        blogPostMapper.insert(post);
        return post;
    }

    public void updatePost(Long id, BlogPostRequest req, Long userId) {
        BlogPost post = blogPostMapper.selectById(id);
        if (post == null || !post.getAuthorId().equals(userId)) {
            throw new RuntimeException("无权限修改");
        }
        post.setTitle(req.getTitle());
        post.setContent(req.getContent());
        if (req.getSummary() != null) post.setSummary(req.getSummary());
        if (req.getCoverUrl() != null) post.setCoverUrl(req.getCoverUrl());
        if (req.getStatus() != null) post.setStatus(req.getStatus());
        blogPostMapper.updateById(post);
    }

    public void deletePost(Long id, Long userId) {
        BlogPost post = blogPostMapper.selectById(id);
        if (post == null || !post.getAuthorId().equals(userId)) {
            throw new RuntimeException("无权限删除");
        }
        blogPostMapper.deleteById(id);
    }
}
```

- [ ] **Step 2: 创建 BlogPostController**

```java
package com.yoursite.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yoursite.dto.ApiResponse;
import com.yoursite.dto.BlogPostListResponse;
import com.yoursite.dto.BlogPostRequest;
import com.yoursite.entity.BlogPost;
import com.yoursite.service.BlogPostService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/posts")
public class BlogPostController {

    private final BlogPostService blogPostService;

    public BlogPostController(BlogPostService blogPostService) {
        this.blogPostService = blogPostService;
    }

    @GetMapping
    public ApiResponse<IPage<BlogPostListResponse>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.success(blogPostService.listPosts(page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<BlogPost> detail(@PathVariable Long id) {
        BlogPost post = blogPostService.getPost(id);
        if (post == null) return ApiResponse.error(404, "文章不存在");
        return ApiResponse.success(post);
    }

    @PostMapping
    public ApiResponse<Map<String, Long>> create(@Valid @RequestBody BlogPostRequest req,
                                                  @AuthenticationPrincipal Long userId) {
        BlogPost post = blogPostService.createPost(req, userId);
        return ApiResponse.success(Map.of("id", post.getId()));
    }

    @PutMapping("/{id}")
    public ApiResponse<Void> update(@PathVariable Long id,
                                     @Valid @RequestBody BlogPostRequest req,
                                     @AuthenticationPrincipal Long userId) {
        blogPostService.updatePost(id, req, userId);
        return ApiResponse.success(null);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id,
                                     @AuthenticationPrincipal Long userId) {
        blogPostService.deletePost(id, userId);
        return ApiResponse.success(null);
    }
}
```

- [ ] **Step 3: Commit**

```bash
git add main-app/src/main/java/com/yoursite/service/BlogPostService.java \
        main-app/src/main/java/com/yoursite/controller/BlogPostController.java
git commit -m "feat: add blog post CRUD — list with mute filter, create, update, delete, view counter"
```

---

### Task 12: Comment 服务与控制器

- Create: `main-app/src/main/java/com/yoursite/service/CommentService.java`
- Create: `main-app/src/main/java/com/yoursite/controller/CommentController.java`

- [ ] **Step 1: 创建 CommentService**

```java
package com.yoursite.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yoursite.dto.CommentRequest;
import com.yoursite.entity.Comment;
import com.yoursite.entity.User;
import com.yoursite.mapper.CommentMapper;
import com.yoursite.mapper.UserMapper;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class CommentService {

    private final CommentMapper commentMapper;
    private final UserMapper userMapper;

    public CommentService(CommentMapper commentMapper, UserMapper userMapper) {
        this.commentMapper = commentMapper;
        this.userMapper = userMapper;
    }

    public record CommentVO(Long id, Long postId, Long userId, String username,
                            String avatarUrl, Long parentId, String content,
                            Date createdAt, List<CommentVO> replies) {}

    public List<CommentVO> getCommentsByPost(Long postId) {
        List<Comment> all = commentMapper.selectList(
                new LambdaQueryWrapper<Comment>()
                        .eq(Comment::getPostId, postId)
                        .orderByAsc(Comment::getCreatedAt));

        Set<Long> userIds = all.stream().map(Comment::getUserId).collect(Collectors.toSet());
        Map<Long, User> userMap = userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        Map<Long, CommentVO> voMap = new LinkedHashMap<>();
        List<CommentVO> roots = new ArrayList<>();

        for (Comment c : all) {
            User u = userMap.get(c.getUserId());
            CommentVO vo = new CommentVO(c.getId(), c.getPostId(), c.getUserId(),
                    u != null ? u.getUsername() : "", u != null ? u.getAvatarUrl() : "",
                    c.getParentId(), c.getContent(), Date.from(c.getCreatedAt()
                            .atZone(java.time.ZoneId.systemDefault()).toInstant()),
                    new ArrayList<>());
            voMap.put(c.getId(), vo);
            if (c.getParentId() == null) {
                roots.add(vo);
            } else {
                CommentVO parent = voMap.get(c.getParentId());
                if (parent != null) {
                    parent.replies().add(vo);
                }
            }
        }
        return roots;
    }

    public CommentVO addComment(Long postId, Long userId, CommentRequest req) {
        Comment c = new Comment();
        c.setPostId(postId);
        c.setUserId(userId);
        c.setParentId(req.getParentId());
        c.setContent(req.getContent());
        commentMapper.insert(c);
        User u = userMapper.selectById(userId);
        return new CommentVO(c.getId(), c.getPostId(), c.getUserId(),
                u.getUsername(), u.getAvatarUrl(), c.getParentId(),
                c.getContent(), new Date(), new ArrayList<>());
    }

    public void deleteComment(Long commentId, Long userId) {
        Comment c = commentMapper.selectById(commentId);
        if (c == null || !c.getUserId().equals(userId)) {
            throw new RuntimeException("无权限删除");
        }
        commentMapper.deleteById(commentId);
    }
}
```

- [ ] **Step 2: 创建 CommentController**

```java
package com.yoursite.controller;

import com.yoursite.dto.ApiResponse;
import com.yoursite.dto.CommentRequest;
import com.yoursite.service.CommentService;
import com.yoursite.service.CommentService.CommentVO;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/posts")
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    @GetMapping("/{postId}/comments")
    public ApiResponse<List<CommentVO>> list(@PathVariable Long postId) {
        return ApiResponse.success(commentService.getCommentsByPost(postId));
    }

    @PostMapping("/{postId}/comments")
    public ApiResponse<CommentVO> create(@PathVariable Long postId,
                                          @Valid @RequestBody CommentRequest req,
                                          @AuthenticationPrincipal Long userId) {
        return ApiResponse.success(commentService.addComment(postId, userId, req));
    }
}

// Separate controller for DELETE /api/comments/{id}
// Create: main-app/src/main/java/com/yoursite/controller/CommentDeleteController.java
@RestController
@RequestMapping("/api/comments")
class CommentDeleteController {

    private final CommentService commentService;

    public CommentDeleteController(CommentService commentService) {
        this.commentService = commentService;
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id,
                                     @AuthenticationPrincipal Long userId) {
        commentService.deleteComment(id, userId);
        return ApiResponse.success(null);
    }
}
```

- [ ] **Step 3: Commit**

```bash
git add main-app/src/main/java/com/yoursite/service/CommentService.java \
        main-app/src/main/java/com/yoursite/controller/CommentController.java \
        main-app/src/main/java/com/yoursite/controller/CommentDeleteController.java
git commit -m "feat: add comment service — nested replies, CRUD"
```

---

### Task 13: File 上传服务与 MinIO 配置

- Create: `main-app/src/main/java/com/yoursite/config/MinioConfig.java`
- Create: `main-app/src/main/java/com/yoursite/service/FileService.java`
- Create: `main-app/src/main/java/com/yoursite/controller/FileController.java`

- [ ] **Step 1: 创建 MinioConfig**

```java
package com.yoursite.config;

import io.minio.MinioClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MinioConfig {

    @Value("${minio.endpoint}")
    private String endpoint;
    @Value("${minio.access-key}")
    private String accessKey;
    @Value("${minio.secret-key}")
    private String secretKey;

    @Bean
    public MinioClient minioClient() {
        return MinioClient.builder()
                .endpoint(endpoint)
                .credentials(accessKey, secretKey)
                .build();
    }
}
```

- [ ] **Step 2: 创建 FileService**

```java
package com.yoursite.service;

import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.UUID;

@Service
public class FileService {

    private final MinioClient minioClient;

    @Value("${minio.bucket}")
    private String bucket;

    public FileService(MinioClient minioClient) {
        this.minioClient = minioClient;
    }

    public String upload(MultipartFile file) {
        String ext = getExtension(file.getOriginalFilename());
        String key = UUID.randomUUID() + ext;
        try (InputStream is = file.getInputStream()) {
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(key)
                    .stream(is, file.getSize(), -1)
                    .contentType(file.getContentType())
                    .build());
        } catch (Exception e) {
            throw new RuntimeException("文件上传失败", e);
        }
        return "/api/files/" + key;
    }

    public InputStream getFile(String key) {
        try {
            return minioClient.getObject(GetObjectArgs.builder()
                    .bucket(bucket)
                    .object(key)
                    .build());
        } catch (Exception e) {
            throw new RuntimeException("文件获取失败", e);
        }
    }

    private String getExtension(String filename) {
        if (filename == null) return "";
        int dot = filename.lastIndexOf('.');
        return dot >= 0 ? filename.substring(dot) : "";
    }
}
```

- [ ] **Step 3: 创建 FileController**

```java
package com.yoursite.controller;

import com.yoursite.dto.ApiResponse;
import com.yoursite.service.FileService;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletResponse;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class FileController {

    private final FileService fileService;

    public FileController(FileService fileService) {
        this.fileService = fileService;
    }

    @PostMapping("/upload/image")
    public ApiResponse<Map<String, String>> uploadImage(@RequestParam("file") MultipartFile file,
                                                         @AuthenticationPrincipal Long userId) {
        String url = fileService.upload(file);
        return ApiResponse.success(Map.of("url", url));
    }

    @GetMapping("/files/{key}")
    public void getFile(@PathVariable String key, HttpServletResponse response) {
        try (InputStream is = fileService.getFile(key);
             OutputStream os = response.getOutputStream()) {
            response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
            is.transferTo(os);
        } catch (Exception e) {
            response.setStatus(404);
        }
    }
}
```

- [ ] **Step 4: Commit**

```bash
git add main-app/src/main/java/com/yoursite/config/MinioConfig.java \
        main-app/src/main/java/com/yoursite/service/FileService.java \
        main-app/src/main/java/com/yoursite/controller/FileController.java
git commit -m "feat: add file upload service with MinIO backend"
```

---

### Task 14: User & ProjectLink 控制器

- Create: `main-app/src/main/java/com/yoursite/controller/UserController.java`
- Create: `main-app/src/main/java/com/yoursite/controller/ProjectLinkController.java`

- [ ] **Step 1: 创建 UserController**

```java
package com.yoursite.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yoursite.dto.ApiResponse;
import com.yoursite.dto.BlogPostListResponse;
import com.yoursite.dto.UserProfileResponse;
import com.yoursite.entity.User;
import com.yoursite.mapper.BlogPostMapper;
import com.yoursite.mapper.UserMapper;
import com.yoursite.service.BlogPostService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserMapper userMapper;
    private final BlogPostMapper blogPostMapper;
    private final BlogPostService blogPostService;

    public UserController(UserMapper userMapper, BlogPostMapper blogPostMapper,
                          BlogPostService blogPostService) {
        this.userMapper = userMapper;
        this.blogPostMapper = blogPostMapper;
        this.blogPostService = blogPostService;
    }

    @GetMapping("/{id}")
    public ApiResponse<UserProfileResponse> profile(@PathVariable Long id) {
        User user = userMapper.selectById(id);
        if (user == null) return ApiResponse.error(404, "用户不存在");
        long postCount = blogPostMapper.selectCount(
                new LambdaQueryWrapper<com.yoursite.entity.BlogPost>()
                        .eq(com.yoursite.entity.BlogPost::getAuthorId, id)
                        .eq(com.yoursite.entity.BlogPost::getStatus, 1));
        return ApiResponse.success(UserProfileResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .avatarUrl(user.getAvatarUrl())
                .bio(user.getBio())
                .postCount(postCount)
                .createdAt(user.getCreatedAt())
                .build());
    }

    @GetMapping("/{id}/posts")
    public ApiResponse<IPage<BlogPostListResponse>> userPosts(
            @PathVariable Long id,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.success(blogPostService.listPostsByUser(page, size, id));
    }

    @PutMapping("/profile")
    public ApiResponse<Void> updateProfile(@RequestBody Map<String, String> body,
                                            @AuthenticationPrincipal Long userId) {
        User user = userMapper.selectById(userId);
        if (body.containsKey("bio")) user.setBio(body.get("bio"));
        if (body.containsKey("avatarUrl")) user.setAvatarUrl(body.get("avatarUrl"));
        userMapper.updateById(user);
        return ApiResponse.success(null);
    }
}
```

- [ ] **Step 2: 创建 ProjectLinkController**

```java
package com.yoursite.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yoursite.dto.ApiResponse;
import com.yoursite.entity.ProjectLink;
import com.yoursite.mapper.ProjectLinkMapper;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects")
public class ProjectLinkController {

    private final ProjectLinkMapper projectLinkMapper;

    public ProjectLinkController(ProjectLinkMapper projectLinkMapper) {
        this.projectLinkMapper = projectLinkMapper;
    }

    @GetMapping
    public ApiResponse<List<ProjectLink>> list() {
        return ApiResponse.success(projectLinkMapper.selectList(
                new LambdaQueryWrapper<ProjectLink>()
                        .orderByAsc(ProjectLink::getSortOrder)));
    }
}
```

- [ ] **Step 3: Commit**

```bash
git add main-app/src/main/java/com/yoursite/controller/UserController.java \
        main-app/src/main/java/com/yoursite/controller/ProjectLinkController.java
git commit -m "feat: add user profile and project link controllers"
```

---

### Task 15: Vue 3 项目初始化

- [ ] **Step 1: 使用 Vite 创建项目**

```bash
cd personal-site
npm create vite@latest frontend -- --template vue-ts
cd frontend
npm install
npm install vue-router@4 pinia axios element-plus @element-plus/icons-vue quill
npm install -D @types/node
```

- [ ] **Step 2: 配置 vite.config.ts**

`frontend/vite.config.ts`:
```typescript
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { resolve } from 'path'

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': resolve(__dirname, 'src'),
    },
  },
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
})
```

- [ ] **Step 3: 创建 main.ts**

`frontend/src/main.ts`:
```typescript
import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import App from './App.vue'
import router from './router'
import './assets/main.css'

const app = createApp(App)
app.use(createPinia())
app.use(router)
app.use(ElementPlus)
app.mount('#app')
```

- [ ] **Step 4: 创建基础 CSS**

`frontend/src/assets/main.css`:
```css
* { margin: 0; padding: 0; box-sizing: border-box; }
body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; }
a { text-decoration: none; color: inherit; }
```

- [ ] **Step 5: Commit**

```bash
git add frontend/
git commit -m "feat: initialize Vue 3 project with Vite, Element Plus, Pinia, Vue Router"
```

---

### Task 16: Vue Router 与 API 层

- Create: `frontend/src/router/index.ts`
- Create: `frontend/src/api/axios.ts`
- Create: `frontend/src/api/auth.ts`
- Create: `frontend/src/api/blog.ts`
- Create: `frontend/src/api/comment.ts`
- Create: `frontend/src/api/user.ts`

- [ ] **Step 1: 创建路由**

`frontend/src/router/index.ts`:
```typescript
import { createRouter, createWebHistory } from 'vue-router'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', name: 'home', component: () => import('@/views/HomePage.vue') },
    { path: '/blog/:id', name: 'blog-detail', component: () => import('@/views/BlogDetailPage.vue') },
    { path: '/editor', name: 'editor-new', component: () => import('@/views/BlogEditorPage.vue'), meta: { requiresAuth: true } },
    { path: '/editor/:id', name: 'editor-edit', component: () => import('@/views/BlogEditorPage.vue'), meta: { requiresAuth: true } },
    { path: '/user/:id', name: 'user-profile', component: () => import('@/views/UserProfilePage.vue') },
    { path: '/login', name: 'login', component: () => import('@/views/LoginPage.vue') },
    { path: '/register', name: 'register', component: () => import('@/views/RegisterPage.vue') },
    { path: '/projects', name: 'projects', component: () => import('@/views/ProjectsPage.vue') },
  ],
})

export default router
```

- [ ] **Step 2: 创建 axios 封装**

`frontend/src/api/axios.ts`:
```typescript
import axios from 'axios'
import { useAuthStore } from '@/stores/auth'
import router from '@/router'

const api = axios.create({ baseURL: '/api' })

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('accessToken')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

api.interceptors.response.use(
  (res) => res,
  async (error) => {
    if (error.response?.status === 401) {
      const authStore = useAuthStore()
      const refreshed = await authStore.tryRefresh()
      if (refreshed) {
        error.config.headers.Authorization = `Bearer ${localStorage.getItem('accessToken')}`
        return api.request(error.config)
      }
      authStore.logout()
      router.push('/login')
    }
    return Promise.reject(error)
  }
)

export default api
```

- [ ] **Step 3: 创建 API 模块**

`frontend/src/api/auth.ts`:
```typescript
import api from './axios'

export const authApi = {
  sendCode: (email: string) => api.post('/auth/send-code', null, { params: { email } }),
  register: (data: { username: string; email: string; password: string; verifyCode: string }) =>
    api.post('/auth/register', data),
  login: (data: { account: string; password: string }) =>
    api.post('/auth/login', data),
  logout: () => api.post('/auth/logout'),
  refresh: () => api.post('/auth/refresh'),
}
```

`frontend/src/api/blog.ts`:
```typescript
import api from './axios'

export const blogApi = {
  list: (page = 1, size = 10) => api.get('/posts', { params: { page, size } }),
  detail: (id: number) => api.get(`/posts/${id}`),
  create: (data: { title: string; content: string; summary: string; coverUrl: string; status: number }) =>
    api.post('/posts', data),
  update: (id: number, data: any) => api.put(`/posts/${id}`, data),
  delete: (id: number) => api.delete(`/posts/${id}`),
  uploadImage: (file: File) => {
    const form = new FormData()
    form.append('file', file)
    return api.post('/upload/image', form)
  },
  userPosts: (userId: number, page = 1, size = 10) =>
    api.get(`/users/${userId}/posts`, { params: { page, size } }),
}
```

`frontend/src/api/comment.ts`:
```typescript
import api from './axios'

export const commentApi = {
  list: (postId: number) => api.get(`/posts/${postId}/comments`),
  create: (postId: number, data: { parentId?: number; content: string }) =>
    api.post(`/posts/${postId}/comments`, data),
  delete: (id: number) => api.delete(`/comments/${id}`),
}
```

`frontend/src/api/user.ts`:
```typescript
import api from './axios'

export const userApi = {
  profile: (id: number) => api.get(`/users/${id}`),
  updateProfile: (data: { bio?: string; avatarUrl?: string }) =>
    api.put('/users/profile', data),
  projects: () => api.get('/projects'),
}
```

- [ ] **Step 4: Commit**

```bash
git add frontend/src/router/ frontend/src/api/
git commit -m "feat: add Vue Router, axios interceptors, and all API modules"
```

---

### Task 17: Pinia Auth Store

- Create: `frontend/src/stores/auth.ts`

- [ ] **Step 1: 创建 auth store**

```typescript
import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { authApi } from '@/api/auth'

export const useAuthStore = defineStore('auth', () => {
  const user = ref<{ id: number; username: string; avatarUrl: string } | null>(null)

  const isLoggedIn = computed(() => !!localStorage.getItem('accessToken'))

  function setAuth(token: string, userId: number, username: string, avatarUrl: string) {
    localStorage.setItem('accessToken', token)
    user.value = { id: userId, username, avatarUrl }
  }

  function logout() {
    localStorage.removeItem('accessToken')
    user.value = null
  }

  async function tryRefresh(): Promise<boolean> {
    try {
      const res = await authApi.refresh()
      localStorage.setItem('accessToken', res.data.data.accessToken)
      return true
    } catch {
      return false
    }
  }

  return { user, isLoggedIn, setAuth, logout, tryRefresh }
})
```

- [ ] **Step 2: Commit**

```bash
git add frontend/src/stores/auth.ts
git commit -m "feat: add Pinia auth store — login state, JWT refresh"
```

---

### Task 18: TopBar 组件与 App.vue

- Create: `frontend/src/components/TopBar.vue`
- Modify: `frontend/src/App.vue`

- [ ] **Step 1: 创建 TopBar.vue**

```vue
<template>
  <el-menu mode="horizontal" :ellipsis="false" class="topbar">
    <div class="topbar-left">
      <el-menu-item index="/" @click="$router.push('/')">
        <span class="logo">MySite</span>
      </el-menu-item>
      <el-menu-item index="/projects" @click="$router.push('/projects')">项目</el-menu-item>
    </div>

    <div class="topbar-right">
      <template v-if="auth.isLoggedIn">
        <el-menu-item index="/editor" @click="$router.push('/editor')">
          <el-button type="primary" size="small">写博客</el-button>
        </el-menu-item>
        <el-sub-menu index="user-menu">
          <template #title>
            <el-avatar :size="32" :src="auth.user?.avatarUrl" />
            <span style="margin-left:8px">{{ auth.user?.username }}</span>
          </template>
          <el-menu-item index="/profile" @click="$router.push(`/user/${auth.user?.id}`)">
            个人主页
          </el-menu-item>
          <el-menu-item index="/logout" @click="handleLogout">退出登录</el-menu-item>
        </el-sub-menu>
      </template>
      <template v-else>
        <el-menu-item index="/login" @click="$router.push('/login')">登录</el-menu-item>
        <el-menu-item index="/register" @click="$router.push('/register')">注册</el-menu-item>
      </template>
    </div>
  </el-menu>
</template>

<script setup lang="ts">
import { useAuthStore } from '@/stores/auth'
import { authApi } from '@/api/auth'
import { useRouter } from 'vue-router'

const auth = useAuthStore()
const router = useRouter()

async function handleLogout() {
  try { await authApi.logout() } catch {}
  auth.logout()
  router.push('/')
}
</script>

<style scoped>
.topbar {
  position: fixed; top: 0; left: 0; right: 0; z-index: 1000;
  display: flex; justify-content: space-between; padding: 0 24px;
}
.topbar-left, .topbar-right { display: flex; align-items: center; }
.logo { font-size: 20px; font-weight: 700; color: #3b82f6; }
</style>
```

- [ ] **Step 2: 修改 App.vue**

`App.vue`:
```vue
<template>
  <TopBar />
  <main class="main-content">
    <router-view />
  </main>
</template>

<script setup lang="ts">
import TopBar from '@/components/TopBar.vue'
</script>

<style>
.main-content {
  margin-top: 60px;
  min-height: calc(100vh - 60px);
  padding: 24px;
  max-width: 1200px;
  margin-inline: auto;
}
</style>
```

- [ ] **Step 3: Commit**

```bash
git add frontend/src/components/TopBar.vue frontend/src/App.vue
git commit -m "feat: add TopBar component (fixed, auth-aware) and App.vue layout"
```

---

### Task 19: LoginPage 与 RegisterPage

- Create: `frontend/src/views/LoginPage.vue`
- Create: `frontend/src/views/RegisterPage.vue`

- [ ] **Step 1: 创建 LoginPage.vue**

```vue
<template>
  <div class="auth-page">
    <el-card class="auth-card">
      <h2>登录</h2>
      <el-form :model="form" label-position="top">
        <el-form-item label="邮箱或用户名">
          <el-input v-model="form.account" placeholder="请输入邮箱或用户名" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" type="password" placeholder="请输入密码"
                    @keyup.enter="handleLogin" />
        </el-form-item>
        <el-button type="primary" :loading="loading" block @click="handleLogin">登录</el-button>
      </el-form>
      <p class="switch-link">还没有账号？<router-link to="/register">立即注册</router-link></p>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { authApi } from '@/api/auth'
import { ElMessage } from 'element-plus'

const router = useRouter()
const auth = useAuthStore()
const loading = ref(false)
const form = reactive({ account: '', password: '' })

async function handleLogin() {
  if (!form.account || !form.password) {
    ElMessage.warning('请填写完整信息'); return
  }
  loading.value = true
  try {
    const res = await authApi.login(form)
    const { accessToken, userId, username, avatarUrl } = res.data.data
    auth.setAuth(accessToken, userId, username, avatarUrl)
    ElMessage.success('登录成功')
    router.push('/')
  } catch (e: any) {
    ElMessage.error(e.response?.data?.message || '登录失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.auth-page { display: flex; justify-content: center; align-items: center; min-height: 80vh; }
.auth-card { width: 400px; }
.auth-card h2 { text-align: center; margin-bottom: 24px; }
.switch-link { text-align: center; margin-top: 16px; color: #999; font-size: 13px; }
.switch-link a { color: #3b82f6; }
</style>
```

- [ ] **Step 2: 创建 RegisterPage.vue**

```vue
<template>
  <div class="auth-page">
    <el-card class="auth-card">
      <h2>注册</h2>
      <el-form :model="form" label-position="top">
        <el-form-item label="用户名">
          <el-input v-model="form.username" placeholder="2-64个字符" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="form.email" placeholder="请输入邮箱" />
        </el-form-item>
        <el-form-item label="验证码">
          <div class="verify-row">
            <el-input v-model="form.verifyCode" placeholder="6位验证码" />
            <el-button :disabled="countdown > 0" @click="sendCode">
              {{ countdown > 0 ? `${countdown}s` : '发送验证码' }}
            </el-button>
          </div>
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" type="password" placeholder="至少6位" />
        </el-form-item>
        <el-button type="primary" :loading="loading" block @click="handleRegister">注册</el-button>
      </el-form>
      <p class="switch-link">已有账号？<router-link to="/login">立即登录</router-link></p>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { authApi } from '@/api/auth'
import { ElMessage } from 'element-plus'

const router = useRouter()
const loading = ref(false)
const countdown = ref(0)

const form = reactive({
  username: '', email: '', password: '', verifyCode: '',
})

async function sendCode() {
  if (!form.email) { ElMessage.warning('请先输入邮箱'); return }
  try {
    await authApi.sendCode(form.email)
    ElMessage.success('验证码已发送')
    countdown.value = 60
    const timer = setInterval(() => {
      countdown.value--
      if (countdown.value <= 0) clearInterval(timer)
    }, 1000)
  } catch {
    ElMessage.error('发送失败')
  }
}

async function handleRegister() {
  if (!form.username || !form.email || !form.password || !form.verifyCode) {
    ElMessage.warning('请填写完整信息'); return
  }
  loading.value = true
  try {
    await authApi.register(form)
    ElMessage.success('注册成功，请登录')
    router.push('/login')
  } catch (e: any) {
    ElMessage.error(e.response?.data?.message || '注册失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.auth-page { display: flex; justify-content: center; align-items: center; min-height: 80vh; }
.auth-card { width: 400px; }
.auth-card h2 { text-align: center; margin-bottom: 24px; }
.switch-link { text-align: center; margin-top: 16px; color: #999; font-size: 13px; }
.switch-link a { color: #3b82f6; }
.verify-row { display: flex; gap: 8px; }
.verify-row .el-button { white-space: nowrap; }
</style>
```

- [ ] **Step 3: Commit**

```bash
git add frontend/src/views/LoginPage.vue frontend/src/views/RegisterPage.vue
git commit -m "feat: add LoginPage and RegisterPage with email verification"
```

---

### Task 20: HomePage 首页

- Create: `frontend/src/views/HomePage.vue`
- Create: `frontend/src/components/BlogCard.vue`

- [ ] **Step 1: 创建 BlogCard.vue**

```vue
<template>
  <el-card class="blog-card" shadow="hover" @click="$router.push(`/blog/${post.id}`)">
    <template v-if="post.coverUrl">
      <img :src="post.coverUrl" class="cover" />
    </template>
    <div class="card-body">
      <h3>{{ post.title }}</h3>
      <p class="summary">{{ post.summary }}</p>
      <div class="meta">
        <span @click.stop="$router.push(`/user/${post.authorId}`)" class="author">
          <el-avatar :size="20" :src="post.authorAvatar" />
          {{ post.authorName }}
        </span>
        <span class="stats">{{ post.viewCount }} 阅读 · {{ post.commentCount }} 评论</span>
        <span class="date">{{ formatDate(post.createdAt) }}</span>
      </div>
    </div>
  </el-card>
</template>

<script setup lang="ts">
defineProps<{ post: any }>()
function formatDate(d: string) {
  return new Date(d).toLocaleDateString('zh-CN')
}
</script>

<style scoped>
.blog-card { cursor: pointer; margin-bottom: 16px; }
.cover { width: 100%; height: 200px; object-fit: cover; border-radius: 4px; }
.card-body { padding: 12px 4px 0; }
.summary { color: #666; font-size: 14px; margin: 8px 0; display: -webkit-box;
  -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.meta { display: flex; align-items: center; gap: 16px; font-size: 13px; color: #999; margin-top: 12px; }
.author { display: flex; align-items: center; gap: 6px; cursor: pointer; color: #333; }
.stats { flex: 1; }
</style>
```

- [ ] **Step 2: 创建 HomePage.vue**

```vue
<template>
  <div class="home">
    <div class="content">
      <div class="post-list">
        <BlogCard v-for="post in posts" :key="post.id" :post="post" />
        <div class="pagination">
          <el-pagination :current-page="page" :page-size="size" :total="total"
                         layout="prev, pager, next" @current-change="loadPosts" />
        </div>
      </div>
      <aside class="sidebar">
        <el-card>
          <h3>关于本站</h3>
          <p>个人博客，记录技术和想法。欢迎交流。</p>
        </el-card>
        <el-card style="margin-top:16px">
          <h3>往期项目</h3>
          <p><router-link to="/projects">查看全部项目 →</router-link></p>
        </el-card>
      </aside>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { blogApi } from '@/api/blog'
import BlogCard from '@/components/BlogCard.vue'

const posts = ref([])
const page = ref(1)
const size = 10
const total = ref(0)

async function loadPosts(p: number) {
  page.value = p
  const res = await blogApi.list(p, size)
  posts.value = res.data.data.records
  total.value = res.data.data.total
}

onMounted(() => loadPosts(1))
</script>

<style scoped>
.content { display: flex; gap: 24px; }
.post-list { flex: 1; min-width: 0; }
.sidebar { width: 300px; flex-shrink: 0; }
.sidebar h3 { margin-bottom: 8px; font-size: 16px; }
.sidebar p { color: #666; font-size: 13px; }
.pagination { display: flex; justify-content: center; margin-top: 24px; }
@media (max-width: 768px) {
  .content { flex-direction: column; }
  .sidebar { width: 100%; }
}
</style>
```

- [ ] **Step 3: Commit**

```bash
git add frontend/src/views/HomePage.vue frontend/src/components/BlogCard.vue
git commit -m "feat: add HomePage with blog list, pagination, and sidebar"
```

---

### Task 21: BlogEditorPage 富文本编辑器

- Create: `frontend/src/views/BlogEditorPage.vue`

- [ ] **Step 1: 创建 BlogEditorPage.vue**

```vue
<template>
  <div class="editor-page">
    <el-input v-model="title" placeholder="文章标题" class="title-input" size="large" />
    <div class="toolbar">
      <el-button @click="saveDraft">保存草稿</el-button>
      <el-button type="primary" @click="publish">发布</el-button>
    </div>
    <div ref="editorRef" class="quill-editor"></div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { blogApi } from '@/api/blog'
import { ElMessage } from 'element-plus'
import Quill from 'quill'
import 'quill/dist/quill.snow.css'

const route = useRoute()
const router = useRouter()

const title = ref('')
const editorRef = ref<HTMLElement>()
let quill: Quill | null = null
const editId = route.params.id as string | undefined

onMounted(async () => {
  quill = new Quill(editorRef.value!, {
    theme: 'snow',
    modules: {
      toolbar: [
        [{ header: [1, 2, 3, false] }], ['bold', 'italic', 'underline'],
        ['image', 'code-block'], [{ list: 'ordered' }, { list: 'bullet' }],
        ['link'], ['clean'],
      ],
    },
    placeholder: '开始写作...',
  })

  // Handle image upload on paste/drop
  quill.getModule('toolbar').addHandler('image', () => {
    const input = document.createElement('input')
    input.type = 'file'; input.accept = 'image/*'
    input.onchange = async () => {
      const file = input.files?.[0]
      if (!file) return
      try {
        const res = await blogApi.uploadImage(file)
        const url = res.data.data.url
        const range = quill!.getSelection()
        quill!.insertEmbed(range?.index || 0, 'image', url)
      } catch {
        ElMessage.error('图片上传失败')
      }
    }
    input.click()
  })

  if (editId) {
    const res = await blogApi.detail(Number(editId))
    const post = res.data.data
    title.value = post.title
    quill.root.innerHTML = post.content || ''
  }
})

onBeforeUnmount(() => { quill = null })

async function save(stat: number) {
  if (!title.value.trim()) { ElMessage.warning('请输入标题'); return }
  const content = quill?.root.innerHTML || ''
  const summary = quill?.getText().slice(0, 200).trim() || ''
  const data = { title: title.value, content, summary, coverUrl: '', status: stat }
  try {
    if (editId) {
      await blogApi.update(Number(editId), data)
      ElMessage.success('更新成功')
    } else {
      const res = await blogApi.create(data)
      ElMessage.success('发布成功')
      router.push(`/blog/${res.data.data.id}`)
    }
  } catch {
    ElMessage.error('操作失败')
  }
}

function saveDraft() { save(0) }
function publish() { save(1) }
</script>

<style scoped>
.editor-page { max-width: 900px; margin: 0 auto; }
.title-input { margin-bottom: 16px; }
.title-input :deep(.el-input__inner) { font-size: 24px; font-weight: 600; }
.toolbar { display: flex; gap: 8px; justify-content: flex-end; margin-bottom: 12px; }
.quill-editor { min-height: 500px; }
</style>
```

- [ ] **Step 2: Commit**

```bash
git add frontend/src/views/BlogEditorPage.vue
git commit -m "feat: add BlogEditorPage with Quill rich text editor and image upload"
```

---

### Task 22: BlogDetailPage 博客详情页

- Create: `frontend/src/views/BlogDetailPage.vue`

- [ ] **Step 1: 创建 BlogDetailPage.vue**

```vue
<template>
  <div class="detail-page" v-if="post">
    <header class="post-header">
      <h1>{{ post.title }}</h1>
      <div class="post-meta">
        <span @click="$router.push(`/user/${post.authorId}`)" class="author-link">
          <el-avatar :size="36" :src="authorAvatar" />
          <span>{{ authorName }}</span>
        </span>
        <span>{{ formatDate(post.createdAt) }} 发布</span>
        <span>{{ views }} 阅读</span>
      </div>
    </header>

    <article class="post-content" v-html="post.content"></article>

    <el-divider />
    <CommentSection :postId="post.id" />
  </div>
  <div v-else class="loading"><el-skeleton :rows="10" animated /></div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { blogApi } from '@/api/blog'
import { userApi } from '@/api/user'
import CommentSection from '@/components/CommentSection.vue'

const route = useRoute()
const post = ref<any>(null)
const authorName = ref('')
const authorAvatar = ref('')

async function load() {
  const id = Number(route.params.id)
  const res = await blogApi.detail(id)
  post.value = res.data.data
  try {
    const u = await userApi.profile(post.value.authorId)
    authorName.value = u.data.data.username
    authorAvatar.value = u.data.data.avatarUrl
  } catch {}
}

const views = computed(() => post.value?.viewCount || 0)

function formatDate(d: string) {
  return new Date(d).toLocaleDateString('zh-CN')
}

onMounted(load)
</script>

<style scoped>
.detail-page { max-width: 800px; margin: 0 auto; }
.post-header { margin-bottom: 32px; }
.post-header h1 { font-size: 32px; margin-bottom: 16px; }
.post-meta { display: flex; align-items: center; gap: 16px; color: #999; font-size: 14px; }
.author-link { display: flex; align-items: center; gap: 8px; cursor: pointer; color: #333; }
.post-content { font-size: 16px; line-height: 1.8; }
.post-content :deep(img) { max-width: 100%; border-radius: 8px; }
.post-content :deep(pre) { background: #f5f5f5; padding: 16px; border-radius: 8px; overflow-x: auto; }
.post-content :deep(blockquote) { border-left: 4px solid #3b82f6; padding-left: 16px; color: #666; margin: 16px 0; }
.loading { max-width: 800px; margin: 0 auto; }
</style>
```

- [ ] **Step 2: Commit**

```bash
git add frontend/src/views/BlogDetailPage.vue
git commit -m "feat: add BlogDetailPage with HTML rendering and post metadata"
```

---

### Task 23: CommentSection 评论组件

- Create: `frontend/src/components/CommentSection.vue`
- Create: `frontend/src/components/CommentItem.vue`

- [ ] **Step 1: 创建 CommentItem.vue**

```vue
<template>
  <div class="comment-item" :style="{ marginLeft: depth > 0 ? '32px' : '0' }">
    <div class="comment-header">
      <span class="comment-user">{{ comment.username }}</span>
      <span class="comment-time">{{ timeAgo }}</span>
    </div>
    <p class="comment-content">{{ comment.content }}</p>
    <div class="comment-actions">
      <el-button link size="small" @click="replying = !replying">回复</el-button>
      <el-button v-if="canDelete" link size="small" type="danger" @click="$emit('delete', comment.id)">删除</el-button>
    </div>
    <div v-if="replying" class="reply-box">
      <el-input v-model="replyContent" placeholder="写下回复..." size="small" />
      <el-button size="small" type="primary" :loading="sending" @click="submitReply">发送</el-button>
    </div>
    <CommentItem v-for="reply in comment.replies" :key="reply.id" :comment="reply" :depth="depth + 1"
                 :currentUserId="currentUserId" @delete="$emit('delete', $event)" @replied="$emit('replied')" />
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { commentApi } from '@/api/comment'

const props = defineProps<{ comment: any; depth: number; currentUserId: number | null }>()
const emit = defineEmits(['delete', 'replied'])

const replying = ref(false)
const replyContent = ref('')
const sending = ref(false)

const canDelete = computed(() =>
  props.currentUserId && props.comment.userId === props.currentUserId
)

const timeAgo = computed(() => {
  const d = new Date(props.comment.createdAt)
  return d.toLocaleDateString('zh-CN')
})

async function submitReply() {
  if (!replyContent.value.trim()) return
  sending.value = true
  try {
    await commentApi.create(props.comment.postId, {
      parentId: props.comment.id,
      content: replyContent.value,
    })
    replyContent.value = ''
    replying.value = false
    emit('replied')
  } finally {
    sending.value = false
  }
}
</script>

<style scoped>
.comment-item { margin-bottom: 12px; }
.comment-header { display: flex; gap: 8px; align-items: center; margin-bottom: 4px; }
.comment-user { font-weight: 600; font-size: 13px; }
.comment-time { font-size: 12px; color: #999; }
.comment-content { font-size: 14px; color: #333; }
.comment-actions { margin-top: 4px; }
.reply-box { display: flex; gap: 8px; margin-top: 8px; }
</style>
```

- [ ] **Step 2: 创建 CommentSection.vue**

```vue
<template>
  <div class="comment-section">
    <h3>评论 ({{ comments.length }})</h3>
    <div class="comment-input">
      <el-input v-model="newComment" type="textarea" :rows="3" placeholder="写下你的评论..." />
      <el-button type="primary" :loading="sending" :disabled="!auth.isLoggedIn" @click="submitComment">
        {{ auth.isLoggedIn ? '发表评论' : '请先登录' }}
      </el-button>
    </div>
    <div v-if="comments.length" class="comments-list">
      <CommentItem v-for="c in comments" :key="c.id" :comment="c" :depth="0"
                   :currentUserId="auth.user?.id || null"
                   @delete="handleDelete" @replied="loadComments" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { commentApi } from '@/api/comment'
import { useAuthStore } from '@/stores/auth'
import { ElMessage } from 'element-plus'
import CommentItem from './CommentItem.vue'

const props = defineProps<{ postId: number }>()
const auth = useAuthStore()
const comments = ref([])
const newComment = ref('')
const sending = ref(false)

async function loadComments() {
  const res = await commentApi.list(props.postId)
  comments.value = res.data.data
}

async function submitComment() {
  if (!newComment.value.trim()) return
  sending.value = true
  try {
    await commentApi.create(props.postId, { content: newComment.value })
    newComment.value = ''
    ElMessage.success('评论成功')
    await loadComments()
  } catch {
    ElMessage.error('评论失败')
  } finally {
    sending.value = false
  }
}

async function handleDelete(commentId: number) {
  try {
    await commentApi.delete(commentId)
    ElMessage.success('已删除')
    await loadComments()
  } catch {
    ElMessage.error('删除失败')
  }
}

onMounted(loadComments)
</script>

<style scoped>
.comment-section { margin-top: 32px; }
.comment-input { display: flex; flex-direction: column; gap: 8px; margin: 16px 0; align-items: flex-end; }
.comments-list { margin-top: 24px; }
</style>
```

- [ ] **Step 3: Commit**

```bash
git add frontend/src/components/CommentSection.vue frontend/src/components/CommentItem.vue
git commit -m "feat: add nested comment section with reply and delete"
```

---

### Task 24: UserProfilePage 与 ProjectsPage

- Create: `frontend/src/views/UserProfilePage.vue`
- Create: `frontend/src/views/ProjectsPage.vue`

- [ ] **Step 1: 创建 UserProfilePage.vue**

```vue
<template>
  <div class="profile-page" v-if="profile">
    <el-card>
      <div class="profile-header">
        <el-avatar :size="80" :src="profile.avatarUrl" />
        <div class="profile-info">
          <h2>{{ profile.username }}</h2>
          <p class="bio">{{ profile.bio || '这个人很懒，什么都没写...' }}</p>
          <p class="stats">共 {{ profile.postCount }} 篇文章 · {{ formatDate(profile.createdAt) }} 加入</p>
        </div>
      </div>
    </el-card>
    <h3 style="margin:24px 0 16px">TA 的文章</h3>
    <BlogCard v-for="post in posts" :key="post.id" :post="post" />
    <div class="pagination">
      <el-pagination :current-page="page" :page-size="size" :total="total"
                     layout="prev, pager, next" @current-change="loadPosts" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { userApi } from '@/api/user'
import { blogApi } from '@/api/blog'
import BlogCard from '@/components/BlogCard.vue'

const route = useRoute()
const profile = ref<any>(null)
const posts = ref([])
const page = ref(1)
const size = 10
const total = ref(0)

async function loadProfile() {
  const id = Number(route.params.id)
  const res = await userApi.profile(id)
  profile.value = res.data.data
}

async function loadPosts(p: number) {
  page.value = p
  const id = Number(route.params.id)
  const res = await blogApi.userPosts(id, p, size)
  posts.value = res.data.data.records
  total.value = res.data.data.total
}

function formatDate(d: string) {
  return new Date(d).toLocaleDateString('zh-CN')
}

onMounted(async () => {
  await loadProfile()
  await loadPosts(1)
})
</script>

<style scoped>
.profile-page { max-width: 800px; margin: 0 auto; }
.profile-header { display: flex; gap: 24px; align-items: center; }
.profile-info h2 { margin-bottom: 8px; }
.bio { color: #666; margin-bottom: 8px; }
.stats { color: #999; font-size: 13px; }
.pagination { display: flex; justify-content: center; margin-top: 24px; }
</style>
```

- [ ] **Step 2: 创建 ProjectsPage.vue**

```vue
<template>
  <div class="projects-page">
    <h2>往期项目</h2>
    <p class="subtitle">以下是我完成的一些项目和技术 Demo</p>
    <div class="project-grid">
      <el-card v-for="p in projects" :key="p.id" class="project-card" shadow="hover">
        <template v-if="p.iconUrl">
          <img :src="p.iconUrl" class="project-icon" />
        </template>
        <h3>{{ p.name }}</h3>
        <p>{{ p.description }}</p>
        <a v-if="p.isExternal" :href="p.url" target="_blank" rel="noopener">
          <el-button type="primary" size="small">查看项目</el-button>
        </a>
        <router-link v-else :to="p.url">
          <el-button type="primary" size="small">查看项目</el-button>
        </router-link>
      </el-card>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { userApi } from '@/api/user'

const projects = ref<any[]>([])

onMounted(async () => {
  const res = await userApi.projects()
  projects.value = res.data.data
})
</script>

<style scoped>
.projects-page { max-width: 1000px; margin: 0 auto; }
.subtitle { color: #666; margin-bottom: 32px; }
.project-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(280px, 1fr)); gap: 20px; }
.project-card h3 { margin: 12px 0 8px; }
.project-card p { color: #666; font-size: 14px; margin-bottom: 12px; }
.project-icon { width: 100%; height: 160px; object-fit: cover; border-radius: 4px; }
</style>
```

- [ ] **Step 3: Commit**

```bash
git add frontend/src/views/UserProfilePage.vue frontend/src/views/ProjectsPage.vue
git commit -m "feat: add UserProfilePage and ProjectsPage"
```

---

### Task 25: Docker 构建与部署配置

- Create: `frontend/Dockerfile`
- Modify: `main-app/src/main/resources/application-prod.yml`

- [ ] **Step 1: 创建前端 Dockerfile**

`frontend/Dockerfile`:
```dockerfile
FROM node:20-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npm run build

FROM nginx:alpine
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
```

- [ ] **Step 2: 创建生产环境配置**

`main-app/src/main/resources/application-prod.yml`:
```yaml
spring:
  datasource:
    url: jdbc:mysql://mysql:3306/personal_site?useUnicode=true&characterEncoding=utf-8&serverTimezone=Asia/Shanghai
  mail:
    host: smtp.qq.com
    port: 587
    username: ${MAIL_USERNAME}
    password: ${MAIL_PASSWORD}

jwt:
  secret: ${JWT_SECRET}

minio:
  endpoint: http://minio:9000
```

- [ ] **Step 3: 创建 .env.example**

`.env.example`:
```bash
MAIL_USERNAME=your-email@qq.com
MAIL_PASSWORD=your-smtp-auth-code
JWT_SECRET=generate-a-random-secret-at-least-256-bits-long
```

- [ ] **Step 4: 验证 Maven 构建**

```bash
cd main-app
mvn compile
```

预期：BUILD SUCCESS

- [ ] **Step 5: Commit**

```bash
git add frontend/Dockerfile main-app/src/main/resources/application-prod.yml .env.example
git commit -m "feat: add Dockerfiles for frontend and production config"
```

---

### Task 26: 最终验证与 Git Tag

- [ ] **Step 1: 验证前端构建**

```bash
cd frontend
npm run build
```

预期：dist/ 目录生成成功

- [ ] **Step 2: 验证完整文件结构**

```bash
cd personal-site
find . -type f -not -path './node_modules/*' -not -path './.git/*' -not -path './target/*' | sort
```

- [ ] **Step 3: 打 MVP tag**

```bash
git add -A
git status
git commit -m "chore: final cleanup for MVP v1.0"
git tag v1.0-mvp
```

- [ ] **Step 4: 验证 tag**

```bash
git log --oneline -1
git tag
```

预期：显示 `v1.0-mvp`

---

## 下一步部署

MVP 代码完成后，部署到阿里云服务器：

```bash
# 在阿里云服务器上
git clone <repo-url> personal-site
cd personal-site
cp .env.example .env
# 编辑 .env 填入真实邮箱密码和 JWT 密钥
docker compose up -d
# 访问 http://<your-server-ip>
```

## 后续版本规划

- v2.0: 收藏、静音、私信、分类标签、个人设置、往期项目容器化集成、SSO
