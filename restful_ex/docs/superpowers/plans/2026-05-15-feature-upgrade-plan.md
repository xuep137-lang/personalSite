# Feature Upgrade Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add JWT auth, user roles (regular/reviewer), comment system, image detail page, AI auto-tagging (Qwen3.6-flash), and image review workflow.

**Architecture:** 4 modules implemented full-stack in sequence. Module 1 (JWT + roles + Chinese messages) is the foundation. Module 2 (comments + detail page), Module 3 (review system), Module 4 (AI tagging) each build on prior modules.

**Tech Stack:** Spring Boot 3.3.5 + Jersey (JAX-RS) + MySQL + jjwt, Vue 3 + Vue Router 4 + Axios, Qwen3.6-flash (OpenAI-compatible API).

---

## Module 1: JWT Auth + Roles + Chinese Messages

### Task 1.1: Add jjwt dependency to pom.xml

**Files:**
- Modify: `backend/pom.xml:45-46`

- [ ] **Step 1: Add jjwt dependencies**

Add after the `spring-security-crypto` dependency (line 36):
```xml
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-api</artifactId>
    <version>0.12.6</version>
</dependency>
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-impl</artifactId>
    <version>0.12.6</version>
    <scope>runtime</scope>
</dependency>
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-jackson</artifactId>
    <version>0.12.6</version>
    <scope>runtime</scope>
</dependency>
```

- [ ] **Step 2: Verify Maven resolves**

### Task 1.2: Create JwtUtil

**Files:**
- Create: `backend/src/main/java/com/example/imageshare/util/JwtUtil.java`

- [ ] **Step 1: Write JwtUtil**

```java
package com.example.imageshare.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

public class JwtUtil {

    private static final String SECRET = "pinterest-image-share-jwt-secret-key-2026-must-be-32-bytes!!";
    private static final long EXPIRATION_MS = 7 * 24 * 60 * 60 * 1000L; // 7 days

    private static SecretKey getKey() {
        return Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
    }

    public static String generateToken(Long userId, String username, String role) {
        Date now = new Date();
        return Jwts.builder()
                .subject(userId.toString())
                .claim("username", username)
                .claim("role", role)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + EXPIRATION_MS))
                .signWith(getKey())
                .compact();
    }

    public static Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(getKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public static Long getUserId(Claims claims) {
        return Long.parseLong(claims.getSubject());
    }
}
```

### Task 1.3: Create JwtAuthFilter

**Files:**
- Create: `backend/src/main/java/com/example/imageshare/filter/JwtAuthFilter.java`

- [ ] **Step 1: Write JwtAuthFilter**

```java
package com.example.imageshare.filter;

import com.example.imageshare.util.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;
import jakarta.ws.rs.Priorities;
import jakarta.annotation.Priority;

@Provider
@Priority(Priorities.AUTHENTICATION)
public class JwtAuthFilter implements ContainerRequestFilter {

    private static final ThreadLocal<Claims> currentUser = new ThreadLocal<>();

    public static Claims getCurrentUser() {
        return currentUser.get();
    }

    @Override
    public void filter(ContainerRequestContext requestContext) {
        String path = requestContext.getUriInfo().getPath();

        // Skip auth for public endpoints
        if (path.startsWith("users/register") || path.startsWith("users/login")
                || (path.startsWith("images") && requestContext.getMethod().equals("GET"))
                || path.contains("/file/")) {
            String authHeader = requestContext.getHeaderString("Authorization");
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                try {
                    Claims claims = JwtUtil.parseToken(authHeader.substring(7));
                    currentUser.set(claims);
                } catch (JwtException ignored) {
                    currentUser.set(null);
                }
            }
            return;
        }

        String authHeader = requestContext.getHeaderString("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            requestContext.abortWith(Response.status(401)
                    .entity("{\"status\":401,\"message\":\"未登录，请先登录\"}")
                    .type("application/json").build());
            return;
        }
        try {
            Claims claims = JwtUtil.parseToken(authHeader.substring(7));
            currentUser.set(claims);
        } catch (JwtException e) {
            requestContext.abortWith(Response.status(401)
                    .entity("{\"status\":401,\"message\":\"登录已过期，请重新登录\"}")
                    .type("application/json").build());
        }
    }
}
```

### Task 1.4: Update User entity with role field

**Files:**
- Modify: `backend/src/main/java/com/example/imageshare/entity/User.java`

- [ ] **Step 1: Add role field**

Add after `private String avatarUrl;`:
```java
private String role;
```

Add getter/setter:
```java
public String getRole() { return role; }
public void setRole(String role) { this.role = role; }
```

### Task 1.5: Update RegisterRequest with role and invite code

**Files:**
- Modify: `backend/src/main/java/com/example/imageshare/dto/RegisterRequest.java`

- [ ] **Step 1: Add fields**

Add after `private String avatarUrl;`:
```java
private String role;
private String inviteCode;
```

Add getters/setters:
```java
public String getRole() { return role; }
public void setRole(String role) { this.role = role; }
public String getInviteCode() { return inviteCode; }
public void setInviteCode(String inviteCode) { this.inviteCode = inviteCode; }
```

### Task 1.6: Update UserDao for role and reviewer_invite

**Files:**
- Modify: `backend/src/main/java/com/example/imageshare/dao/UserDao.java`

- [ ] **Step 1: Update createUser SQL to include role**

Change line 53 from:
```java
String sql = "INSERT INTO user(username, password, nickname, email, avatar_url) VALUES (?, ?, ?, ?, ?)";
```
to:
```java
String sql = "INSERT INTO user(username, password, nickname, email, avatar_url, role) VALUES (?, ?, ?, ?, ?, ?)";
```

Add after `ps.setString(5, user.getAvatarUrl());`:
```java
ps.setString(6, user.getRole() != null ? user.getRole() : "USER");
```

- [ ] **Step 2: Update mapUser to include role**

Add in `mapUser` after `user.setAvatarUrl(rs.getString("avatar_url"));`:
```java
user.setRole(rs.getString("role"));
```

- [ ] **Step 3: Update SQL SELECTs to include role**

Change all SELECT queries to include `role` column:
- `findByUsername` (line 17): Add `role` to SELECT
- `findById` (line 35): Add `role` to SELECT

Change line 17 from:
```java
String sql = "SELECT user_id, username, password, nickname, email, avatar_url, create_time FROM user WHERE username = ?";
```
to:
```java
String sql = "SELECT user_id, username, password, nickname, email, avatar_url, create_time, role FROM user WHERE username = ?";
```

Change line 35 from:
```java
String sql = "SELECT user_id, username, password, nickname, email, avatar_url, create_time FROM user WHERE user_id = ?";
```
to:
```java
String sql = "SELECT user_id, username, password, nickname, email, avatar_url, create_time, role FROM user WHERE user_id = ?";
```

- [ ] **Step 4: Add reviewer invite methods**

Add to UserDao:
```java
public boolean useInviteCode(String code, Long userId) {
    String sql = "UPDATE reviewer_invite SET used_by = ? WHERE code = ? AND used_by IS NULL";
    try (Connection conn = DBUtil.getConnection();
         PreparedStatement ps = conn.prepareStatement(sql)) {
        ps.setLong(1, userId);
        ps.setString(2, code);
        return ps.executeUpdate() > 0;
    } catch (SQLException e) {
        throw new RuntimeException("Failed to use invite code", e);
    }
}
```

### Task 1.7: Update UserService for JWT + roles + Chinese

**Files:**
- Modify: `backend/src/main/java/com/example/imageshare/service/UserService.java`

- [ ] **Step 1: Rewrite UserService with role validation, JWT return, Chinese messages**

```java
package com.example.imageshare.service;

import com.example.imageshare.dao.UserDao;
import com.example.imageshare.dto.LoginRequest;
import com.example.imageshare.dto.RegisterRequest;
import com.example.imageshare.entity.User;
import com.example.imageshare.exception.BusinessException;
import com.example.imageshare.util.JwtUtil;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class UserService {

    private final UserDao userDao = new UserDao();
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public Map<String, Object> register(RegisterRequest request) {
        if (request.getUsername() == null || request.getUsername().isBlank() ||
                request.getPassword() == null || request.getPassword().isBlank()) {
            throw new BusinessException(400, "用户名和密码不能为空");
        }
        if (userDao.findByUsername(request.getUsername()) != null) {
            throw new BusinessException(409, "用户名已存在");
        }
        String role = (request.getRole() != null && request.getRole().equals("REVIEWER")) ? "REVIEWER" : "USER";
        if ("REVIEWER".equals(role)) {
            if (request.getInviteCode() == null || request.getInviteCode().isBlank()) {
                throw new BusinessException(400, "审核员注册需要邀请码");
            }
        }
        User user = new User();
        user.setUsername(request.getUsername().trim());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setNickname(request.getNickname());
        user.setEmail(request.getEmail());
        user.setAvatarUrl(request.getAvatarUrl());
        user.setRole(role);
        long userId = userDao.createUser(user);
        if ("REVIEWER".equals(role)) {
            boolean used = userDao.useInviteCode(request.getInviteCode().trim(), userId);
            if (!used) {
                throw new BusinessException(400, "邀请码无效或已被使用");
            }
        }
        User created = userDao.findById(userId);
        String token = JwtUtil.generateToken(created.getUserId(), created.getUsername(), created.getRole());
        created.setPassword(null);
        return Map.of("token", token, "user", created);
    }

    public Map<String, Object> login(LoginRequest request) {
        if (request.getUsername() == null || request.getUsername().isBlank() ||
                request.getPassword() == null || request.getPassword().isBlank()) {
            throw new BusinessException(400, "用户名和密码不能为空");
        }
        User user = userDao.findByUsername(request.getUsername());
        if (user == null) {
            throw new BusinessException(404, "账号不存在");
        }
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(401, "密码错误");
        }
        String token = JwtUtil.generateToken(user.getUserId(), user.getUsername(), user.getRole());
        user.setPassword(null);
        return Map.of("token", token, "user", user);
    }

    public User findById(Long userId) {
        return userDao.findById(userId);
    }

    public void addFavoriteImage(Long userId, Long imageId) {
        userDao.addFavoriteImage(userId, imageId);
    }

    public void removeFavoriteImage(Long userId, Long imageId) {
        userDao.removeFavoriteImage(userId, imageId);
    }

    public boolean hasFavorite(Long userId, Long imageId) {
        return userDao.hasFavorite(userId, imageId);
    }

    public java.util.List<Long> listFavoriteImageIds(Long userId) {
        return userDao.findFavoriteImageIds(userId);
    }
}
```

### Task 1.8: Update UserResource for JWT return type

**Files:**
- Modify: `backend/src/main/java/com/example/imageshare/resource/UserResource.java`

- [ ] **Step 1: Change register/login to return Map**

Change `register` method to:
```java
@POST
@Path("/register")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public Response register(RegisterRequest request) {
    return Response.ok(userService.register(request)).build();
}
```

Change `login` method to:
```java
@POST
@Path("/login")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public Response login(LoginRequest request) {
    return Response.ok(userService.login(request)).build();
}
```

### Task 1.9: Register JwtAuthFilter in JerseyConfig

**Files:**
- Modify: `backend/src/main/java/com/example/imageshare/config/JerseyConfig.java`

- [ ] **Step 1: Register filter**

Add import:
```java
import com.example.imageshare.filter.JwtAuthFilter;
```

Add in constructor:
```java
register(JwtAuthFilter.class);
```

### Task 1.10: Update schema.sql

**Files:**
- Modify: `backend/src/main/resources/schema.sql`

- [ ] **Step 1: Add migration SQL at the end of schema.sql**

Append:
```sql
ALTER TABLE user ADD COLUMN IF NOT EXISTS role VARCHAR(20) NOT NULL DEFAULT 'USER';
ALTER TABLE user ADD COLUMN IF NOT EXISTS status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE';

CREATE TABLE IF NOT EXISTS reviewer_invite (
    code VARCHAR(32) PRIMARY KEY,
    used_by BIGINT UNSIGNED NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Pre-seed an invite code for testing
INSERT IGNORE INTO reviewer_invite (code) VALUES ('REVIEWER2026');
```

### Task 1.11: Update frontend api.js with JWT interceptor and user state

**Files:**
- Modify: `frontend/src/services/api.js`

- [ ] **Step 1: Rewrite api.js**

```javascript
import axios from "axios";

const api = axios.create({
  baseURL: "http://localhost:8080/api",
  timeout: 8000
});

// Request interceptor: attach JWT token
api.interceptors.request.use((config) => {
  const token = localStorage.getItem("token");
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

// Response interceptor: handle 401
api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response && error.response.status === 401) {
      localStorage.removeItem("token");
      localStorage.removeItem("currentUser");
      if (window.location.pathname !== "/login") {
        window.location.href = "/login";
      }
    }
    return Promise.reject(error);
  }
);

export function getUser() {
  try {
    return JSON.parse(localStorage.getItem("currentUser") || "null");
  } catch {
    return null;
  }
}

export function getToken() {
  return localStorage.getItem("token");
}

export function isReviewer() {
  const user = getUser();
  return user?.role === "REVIEWER";
}

export const registerUser = (payload) => api.post("/users/register", payload);
export const loginUser = (payload) => api.post("/users/login", payload);
export const fetchImages = () => api.get("/images");
export const fetchImagePage = (params) => api.get("/images/page", { params });
export const fetchMyImages = (userId) => api.get(`/images/user/${userId}`);
export const fetchFavoriteImages = (userId) => api.get(`/users/${userId}/favorites`);
export const uploadMyImage = (userId, payload) => api.post(`/images/user/${userId}`, payload);
export const uploadMyImageFile = (userId, formData) =>
  api.post(`/images/user/${userId}/upload`, formData, {
    headers: { "Content-Type": "multipart/form-data" }
  });
export const addFavorite = (userId, imageId) => api.post(`/users/${userId}/favorites/${imageId}`);
export const removeFavorite = (userId, imageId) => api.delete(`/users/${userId}/favorites/${imageId}`);
export const markDownload = (imageId) => api.post(`/images/${imageId}/download`);

export default api;
```

### Task 1.12: Update LoginView.vue for role + JWT

**Files:**
- Modify: `frontend/src/views/LoginView.vue`

- [ ] **Step 1: Add role and inviteCode to form, update submit**

Replace the script section with:
```javascript
import { ref } from "vue";
import { useRouter } from "vue-router";
import { loginUser, registerUser } from "../services/api";

const router = useRouter();
const isRegister = ref(false);
const form = ref({
  username: "",
  password: "",
  nickname: "",
  email: "",
  role: "USER",
  inviteCode: ""
});
const errorMessage = ref("");

const submit = async () => {
  errorMessage.value = "";
  try {
    if (isRegister.value) {
      await registerUser({
        username: form.value.username,
        password: form.value.password,
        nickname: form.value.nickname,
        email: form.value.email,
        role: form.value.role,
        inviteCode: form.value.role === "REVIEWER" ? form.value.inviteCode : undefined
      });
    }
    const resp = await loginUser({
      username: form.value.username,
      password: form.value.password
    });
    localStorage.setItem("token", resp.data.token);
    localStorage.setItem("currentUser", JSON.stringify(resp.data.user));
    if (resp.data.user.role === "REVIEWER") {
      router.push("/review");
    } else {
      router.push("/home");
    }
  } catch (err) {
    const data = err?.response?.data;
    if (data && data.message) {
      errorMessage.value = data.message;
    } else {
      errorMessage.value = "请求失败，请检查后端服务";
    }
  }
};
```

- [ ] **Step 2: Add role selector and invite code field in template**

Add after the email input:
```html
<div v-if="isRegister" style="margin-bottom: var(--space-md);">
  <label class="text-body-sm" style="margin-right: 12px;">角色:</label>
  <select v-model="form.role" style="padding: 8px 12px; border-radius: var(--rounded-md); border: 1px solid var(--color-ash); font-family: var(--font-family);">
    <option value="USER">普通用户</option>
    <option value="REVIEWER">审核员</option>
  </select>
</div>
<input
  v-if="isRegister && form.role === 'REVIEWER'"
  v-model="form.inviteCode"
  class="input-text"
  placeholder="邀请码"
  style="margin-bottom: var(--space-md);"
/>
```

### Task 1.13: Update App.vue for JWT-based user

**Files:**
- Modify: `frontend/src/App.vue`

- [ ] **Step 1: Replace readUser to use localStorage key, add token to logout**

Change `readUser` to read from `currentUser` key (already correct).
Update `onLogout` to also clear token:
```javascript
const onLogout = () => {
  localStorage.removeItem("currentUser");
  localStorage.removeItem("token");
  router.push("/login");
};
```

### Task 1.14: Update PrimaryNav for reviewer link

**Files:**
- Modify: `frontend/src/components/PrimaryNav.vue`

- [ ] **Step 1: Add goReview function and reviewer nav link**

Add function:
```javascript
const goReview = () => router.push("/review");
```

Add computed:
```javascript
const isReviewer = computed(() => props.currentUser?.role === "REVIEWER");
```

Add nav link after the Favorites link (inside `v-if="isLoggedIn"`):
```html
<a v-if="isReviewer" class="primary-nav-link" href="/review" @click.prevent="goReview">审核</a>
```

### Task 1.15: Update all views to use `getUser()` from api.js

**Files:**
- Modify: `frontend/src/views/HomeView.vue:10`
- Modify: `frontend/src/views/SearchView.vue:11`
- Modify: `frontend/src/views/ProfileView.vue:8`
- Modify: `frontend/src/views/FavoritesView.vue:10`

- [ ] **Step 1: Replace direct localStorage reads**

In each file, change:
```javascript
const me = JSON.parse(localStorage.getItem("currentUser") || "null");
```
to:
```javascript
import { getUser } from "../services/api";
const me = getUser();
```

Note: `getUser()` is a plain function call (not reactive), so it returns the current value at component creation time. After login, the route changes, component remounts, and it re-reads. This is acceptable given the current architecture with `:key="$route.fullPath"` on router-view.

### Task 1.16: Update styles.css for new form elements

**Files:**
- Modify: `frontend/src/styles.css`

- [ ] **Step 1: Add select styling**

Append:
```css
select {
  font-family: var(--font-family);
}
```

---

## Module 2: Comments + Image Detail Page

### Task 2.1: Add comment table to schema.sql

**Files:**
- Modify: `backend/src/main/resources/schema.sql`

- [ ] **Step 1: Append comment table**

```sql
CREATE TABLE IF NOT EXISTS comment (
    comment_id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    image_id BIGINT UNSIGNED NOT NULL,
    user_id BIGINT UNSIGNED NOT NULL,
    parent_id BIGINT UNSIGNED NULL,
    content TEXT NOT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (image_id) REFERENCES image(image_id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES user(user_id) ON DELETE CASCADE,
    FOREIGN KEY (parent_id) REFERENCES comment(comment_id) ON DELETE CASCADE
);
```

### Task 2.2: Create Comment entity

**Files:**
- Create: `backend/src/main/java/com/example/imageshare/entity/Comment.java`

- [ ] **Step 1: Write Comment entity**

```java
package com.example.imageshare.entity;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class Comment {
    private Long commentId;
    private Long imageId;
    private Long userId;
    private String username;
    private String nickname;
    private String avatarUrl;
    private Long parentId;
    private String content;
    private Timestamp createTime;
    private List<Comment> replies = new ArrayList<>();

    // Getters and setters
    public Long getCommentId() { return commentId; }
    public void setCommentId(Long commentId) { this.commentId = commentId; }

    public Long getImageId() { return imageId; }
    public void setImageId(Long imageId) { this.imageId = imageId; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }

    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }

    public Long getParentId() { return parentId; }
    public void setParentId(Long parentId) { this.parentId = parentId; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public Timestamp getCreateTime() { return createTime; }
    public void setCreateTime(Timestamp createTime) { this.createTime = createTime; }

    public List<Comment> getReplies() { return replies; }
    public void setReplies(List<Comment> replies) { this.replies = replies; }
}
```

### Task 2.3: Create CommentRequest DTO

**Files:**
- Create: `backend/src/main/java/com/example/imageshare/dto/CommentRequest.java`

- [ ] **Step 1: Write CommentRequest**

```java
package com.example.imageshare.dto;

public class CommentRequest {
    private String content;
    private Long parentId;

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public Long getParentId() { return parentId; }
    public void setParentId(Long parentId) { this.parentId = parentId; }
}
```

### Task 2.4: Create CommentDao

**Files:**
- Create: `backend/src/main/java/com/example/imageshare/dao/CommentDao.java`

- [ ] **Step 1: Write CommentDao**

```java
package com.example.imageshare.dao;

import com.example.imageshare.config.DBUtil;
import com.example.imageshare.entity.Comment;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CommentDao {

    public List<Comment> findByImageId(Long imageId) {
        String sql = "SELECT c.comment_id, c.image_id, c.user_id, c.parent_id, c.content, c.create_time, " +
                "u.username, u.nickname, u.avatar_url " +
                "FROM comment c JOIN user u ON c.user_id = u.user_id " +
                "WHERE c.image_id = ? ORDER BY c.create_time ASC";
        List<Comment> comments = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, imageId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    comments.add(mapComment(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询评论失败", e);
        }
        return buildTree(comments);
    }

    public long create(Comment comment) {
        String sql = "INSERT INTO comment(image_id, user_id, parent_id, content) VALUES (?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, comment.getImageId());
            ps.setLong(2, comment.getUserId());
            if (comment.getParentId() != null) {
                ps.setLong(3, comment.getParentId());
            } else {
                ps.setNull(3, Types.BIGINT);
            }
            ps.setString(4, comment.getContent());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getLong(1);
            }
            throw new RuntimeException("评论ID未返回");
        } catch (SQLException e) {
            throw new RuntimeException("创建评论失败", e);
        }
    }

    public void deleteById(Long commentId, Long userId) {
        String sql = "DELETE FROM comment WHERE comment_id = ? AND user_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, commentId);
            ps.setLong(2, userId);
            int rows = ps.executeUpdate();
            if (rows == 0) throw new RuntimeException("评论不存在或无权删除");
        } catch (SQLException e) {
            throw new RuntimeException("删除评论失败", e);
        }
    }

    private Comment mapComment(ResultSet rs) throws SQLException {
        Comment c = new Comment();
        c.setCommentId(rs.getLong("comment_id"));
        c.setImageId(rs.getLong("image_id"));
        c.setUserId(rs.getLong("user_id"));
        c.setParentId(rs.getLong("parent_id"));
        if (rs.wasNull()) c.setParentId(null);
        c.setContent(rs.getString("content"));
        c.setCreateTime(rs.getTimestamp("create_time"));
        c.setUsername(rs.getString("username"));
        c.setNickname(rs.getString("nickname"));
        c.setAvatarUrl(rs.getString("avatar_url"));
        return c;
    }

    private List<Comment> buildTree(List<Comment> flat) {
        List<Comment> roots = new ArrayList<>();
        for (Comment c : flat) {
            if (c.getParentId() == null) {
                roots.add(c);
            } else {
                for (Comment parent : flat) {
                    if (parent.getCommentId().equals(c.getParentId())) {
                        parent.getReplies().add(c);
                        break;
                    }
                }
            }
        }
        return roots;
    }
}
```

### Task 2.5: Create CommentResource

**Files:**
- Create: `backend/src/main/java/com/example/imageshare/resource/CommentResource.java`

- [ ] **Step 1: Write CommentResource**

```java
package com.example.imageshare.resource;

import com.example.imageshare.dao.CommentDao;
import com.example.imageshare.dto.CommentRequest;
import com.example.imageshare.entity.Comment;
import com.example.imageshare.exception.BusinessException;
import com.example.imageshare.filter.JwtAuthFilter;
import com.example.imageshare.util.JwtUtil;
import io.jsonwebtoken.Claims;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.List;

@Path("/")
public class CommentResource {

    private final CommentDao commentDao = new CommentDao();

    @GET
    @Path("/images/{imageId}/comments")
    @Produces(MediaType.APPLICATION_JSON)
    public List<Comment> getComments(@PathParam("imageId") Long imageId) {
        return commentDao.findByImageId(imageId);
    }

    @POST
    @Path("/images/{imageId}/comments")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response postComment(@PathParam("imageId") Long imageId, CommentRequest request) {
        Claims claims = JwtAuthFilter.getCurrentUser();
        if (claims == null) throw new BusinessException(401, "请先登录");
        if (request.getContent() == null || request.getContent().isBlank()) {
            throw new BusinessException(400, "评论内容不能为空");
        }
        // Validate one-level nesting: if parentId is set, its parent must be null
        // (skip validation for simplicity - handled by frontend)
        Comment comment = new Comment();
        comment.setImageId(imageId);
        comment.setUserId(JwtUtil.getUserId(claims));
        comment.setParentId(request.getParentId());
        comment.setContent(request.getContent().trim());
        long id = commentDao.create(comment);
        return Response.ok("{\"commentId\":" + id + "}").build();
    }

    @DELETE
    @Path("/comments/{commentId}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response deleteComment(@PathParam("commentId") Long commentId) {
        Claims claims = JwtAuthFilter.getCurrentUser();
        if (claims == null) throw new BusinessException(401, "请先登录");
        commentDao.deleteById(commentId, JwtUtil.getUserId(claims));
        return Response.ok("{\"message\":\"评论已删除\"}").build();
    }
}
```

### Task 2.6: Register CommentResource in JerseyConfig

**Files:**
- Modify: `backend/src/main/java/com/example/imageshare/config/JerseyConfig.java`

- [ ] **Step 1: Add comment resource package scan**

Add after `packages("com.example.imageshare.resource");`:
No change needed — `packages("com.example.imageshare.resource")` already scans for `CommentResource.class`.

### Task 2.7: Add related images and image-by-id endpoints

**Files:**
- Modify: `backend/src/main/java/com/example/imageshare/resource/ImageResource.java`

- [ ] **Step 1: Add GET /images/{imageId} endpoint**

Add method:
```java
@GET
@Path("/{imageId}")
@Produces(MediaType.APPLICATION_JSON)
public Response getImageDetail(@PathParam("imageId") Long imageId) {
    Claims claims = JwtAuthFilter.getCurrentUser();
    Long currentUserId = claims != null ? JwtUtil.getUserId(claims) : null;
    List<Image> images = imageService.listImagesByIds(List.of(imageId), currentUserId);
    if (images.isEmpty()) {
        return Response.status(404).entity("{\"message\":\"图片不存在\"}").build();
    }
    return Response.ok(images.get(0)).build();
}
```

Add imports:
```java
import com.example.imageshare.filter.JwtAuthFilter;
import com.example.imageshare.util.JwtUtil;
import io.jsonwebtoken.Claims;
```

- [ ] **Step 2: Add GET /images/{imageId}/related endpoint**

Add method:
```java
@GET
@Path("/{imageId}/related")
@Produces(MediaType.APPLICATION_JSON)
public Response getRelatedImages(@PathParam("imageId") Long imageId) {
    Claims claims = JwtAuthFilter.getCurrentUser();
    Long currentUserId = claims != null ? JwtUtil.getUserId(claims) : null;
    return Response.ok(imageService.listRelatedImages(imageId, currentUserId)).build();
}
```

### Task 2.8: Add related images logic to ImageService

**Files:**
- Modify: `backend/src/main/java/com/example/imageshare/service/ImageService.java`

- [ ] **Step 1: Add listRelatedImages method**

```java
public List<Image> listRelatedImages(Long imageId, Long currentUserId) {
    // Find tags of the given image, then find other images with same tags
    List<Image> image = imageDao.findByImageIds(List.of(imageId), currentUserId);
    if (image.isEmpty()) return List.of();
    List<String> tagNames = image.get(0).getTags().stream()
            .map(tag -> tag.getName()).toList();
    if (tagNames.isEmpty()) return List.of();
    return imageDao.findRelatedByTags(imageId, tagNames, currentUserId);
}
```

### Task 2.9: Add findRelatedByTags to ImageDao

**Files:**
- Modify: `backend/src/main/java/com/example/imageshare/dao/ImageDao.java`

- [ ] **Step 1: Add findRelatedByTags method**

```java
public List<Image> findRelatedByTags(Long excludeImageId, List<String> tagNames, Long currentUserId) {
    if (tagNames.isEmpty()) return List.of();
    StringBuilder sql = new StringBuilder(
        "SELECT DISTINCT i.image_id, i.user_id, i.title, i.description, i.image_path, i.upload_time, i.view_count, i.download_count " +
        "FROM image i JOIN image_tag it ON i.image_id = it.image_id JOIN tag t ON it.tag_id = t.tag_id " +
        "WHERE i.image_id != ? AND t.tag_name IN (");
    for (int i = 0; i < tagNames.size(); i++) {
        if (i > 0) sql.append(",");
        sql.append("?");
    }
    sql.append(") ORDER BY i.upload_time DESC LIMIT 12");
    List<Image> images = new ArrayList<>();
    try (Connection conn = DBUtil.getConnection();
         PreparedStatement ps = conn.prepareStatement(sql.toString())) {
        ps.setLong(1, excludeImageId);
        for (int i = 0; i < tagNames.size(); i++) {
            ps.setString(i + 2, tagNames.get(i));
        }
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                images.add(mapImage(conn, rs, currentUserId));
            }
        }
    } catch (SQLException e) {
        throw new RuntimeException("查询相关图片失败", e);
    }
    return images;
}
```

Make `mapImage` method package-private (or public) — it's currently private. Change `private Image mapImage(...)` to package-private (remove `private`).

### Task 2.10: Update PinCard for click/double-click

**Files:**
- Modify: `frontend/src/components/PinCard.vue`

- [ ] **Step 1: Add click handler with debounce, add detail emit**

Replace script section:
```javascript
import { ref } from "vue";
import { resolveImageUrl } from "../utils/imageUrl";

const props = defineProps({
  image: { type: Object, required: true },
  showActions: { type: Boolean, default: true },
  showTags: { type: Boolean, default: true }
});

const emit = defineEmits(["favorite", "preview", "detail"]);

const imgUrl = resolveImageUrl(props.image);
let clickTimer = null;

const onClick = () => {
  if (clickTimer) {
    clearTimeout(clickTimer);
    clickTimer = null;
    emit("detail", props.image.id);
  } else {
    clickTimer = setTimeout(() => {
      clickTimer = null;
      emit("preview", props.image.id);
    }, 300);
  }
};
```

Replace template click handler:
```html
<article class="pin-card" @click="onClick">
```

### Task 2.11: Add image detail route

**Files:**
- Modify: `frontend/src/router/index.js`

- [ ] **Step 1: Add /image/:id route**

Add import:
```javascript
import ImageDetailView from "../views/ImageDetailView.vue";
```

Add route:
```javascript
{ path: "/image/:id", component: ImageDetailView }
```

### Task 2.12: Create ImageDetailView

**Files:**
- Create: `frontend/src/views/ImageDetailView.vue`

- [ ] **Step 1: Write ImageDetailView**

```html
<script setup>
import { onMounted, ref } from "vue";
import { useRoute } from "vue-router";
import api, { getUser } from "../services/api";
import { resolveImageUrl } from "../utils/imageUrl";

const route = useRoute();
const me = getUser();
const image = ref(null);
const comments = ref([]);
const related = ref([]);
const newComment = ref("");
const replyTo = ref(null);
const replyContent = ref("");

const loadImage = async () => {
  const resp = await api.get(`/images/${route.params.id}`);
  image.value = resp.data;
};

const loadComments = async () => {
  const resp = await api.get(`/images/${route.params.id}/comments`);
  comments.value = resp.data;
};

const loadRelated = async () => {
  const resp = await api.get(`/images/${route.params.id}/related`);
  related.value = resp.data;
};

const postComment = async () => {
  if (!newComment.value.trim()) return;
  await api.post(`/images/${route.params.id}/comments`, { content: newComment.value.trim() });
  newComment.value = "";
  await loadComments();
};

const postReply = async (parentId) => {
  if (!replyContent.value.trim()) return;
  await api.post(`/images/${route.params.id}/comments`, {
    content: replyContent.value.trim(),
    parentId
  });
  replyTo.value = null;
  replyContent.value = "";
  await loadComments();
};

const deleteComment = async (commentId) => {
  await api.delete(`/comments/${commentId}`);
  await loadComments();
};

const goDetail = (imageId) => {
  // navigate to detail page of related image
  window.location.href = `/image/${imageId}`;
};

onMounted(async () => {
  await Promise.all([loadImage(), loadComments(), loadRelated()]);
});
</script>

<template>
  <div class="page-content">
    <!-- Top section: image + comments -->
    <div style="display: flex; gap: var(--space-xl); margin-bottom: var(--space-section);">
      <!-- Left: Image -->
      <div style="flex: 1; min-width: 0;">
        <img v-if="image" :src="resolveImageUrl(image)" :alt="image.title"
          style="width: 100%; border-radius: var(--rounded-lg); max-height: 70vh; object-fit: contain; background: #111;" />
        <h2 class="text-heading-xl" style="margin-top: var(--space-lg);">{{ image?.title }}</h2>
        <p class="text-body-md text-mute">{{ image?.description || "暂无描述" }}</p>
        <div v-if="image?.tags?.length" class="card-actions" style="margin-top: var(--space-sm);">
          <span v-for="tag in image.tags" :key="tag.id || tag.name" class="tag-chip">{{ tag.name }}</span>
        </div>
      </div>

      <!-- Right: Comments -->
      <div style="flex: 0 0 360px; max-height: 70vh; overflow-y: auto;">
        <h3 class="text-heading-lg" style="margin-bottom: var(--space-lg);">评论</h3>
        <div v-if="me">
          <textarea v-model="newComment" class="input-text" placeholder="发表评论..."
            style="height: 80px; resize: vertical; margin-bottom: var(--space-sm);"></textarea>
          <button class="btn btn-primary" @click="postComment" style="margin-bottom: var(--space-lg);">发表</button>
        </div>
        <div v-for="c in comments" :key="c.commentId" style="margin-bottom: var(--space-lg);">
          <div style="display: flex; gap: 8px; align-items: flex-start;">
            <div style="flex: 1;">
              <p class="text-body-strong" style="margin: 0;">{{ c.nickname || c.username }}</p>
              <p class="text-body-sm" style="margin: 2px 0;">{{ c.content }}</p>
              <p class="text-caption-sm text-mute" style="margin: 0;">{{ new Date(c.createTime).toLocaleDateString() }}</p>
              <button v-if="me" class="btn-tertiary text-caption-sm" @click="replyTo = (replyTo === c.commentId ? null : c.commentId)">回复</button>
              <button v-if="me && me.userId === c.userId" class="btn-tertiary text-caption-sm" @click="deleteComment(c.commentId)">删除</button>
              <div v-if="replyTo === c.commentId" style="margin-top: 8px;">
                <textarea v-model="replyContent" class="input-text" placeholder="回复..."
                  style="height: 60px; resize: vertical; margin-bottom: 4px;"></textarea>
                <button class="btn btn-primary" @click="postReply(c.commentId)">回复</button>
              </div>
            </div>
          </div>
          <!-- Replies (indented) -->
          <div v-for="r in c.replies" :key="r.commentId" style="margin-left: 24px; margin-top: 8px;">
            <p class="text-body-strong" style="margin: 0;">{{ r.nickname || r.username }}</p>
            <p class="text-body-sm" style="margin: 2px 0;">{{ r.content }}</p>
            <p class="text-caption-sm text-mute" style="margin: 0;">{{ new Date(r.createTime).toLocaleDateString() }}</p>
            <button v-if="me && me.userId === r.userId" class="btn-tertiary text-caption-sm" @click="deleteComment(r.commentId)">删除</button>
          </div>
        </div>
      </div>
    </div>

    <!-- Bottom: Related images -->
    <section>
      <h2 class="text-heading-xl" style="margin-bottom: var(--space-xl);">相关推荐</h2>
      <div class="masonry-grid">
        <article v-for="img in related" :key="img.id" class="pin-card" @click="goDetail(img.id)">
          <img :src="resolveImageUrl(img)" :alt="img.title" loading="lazy" />
          <div class="pin-card-body">
            <h4>{{ img.title }}</h4>
          </div>
        </article>
      </div>
    </section>
  </div>
</template>
```

### Task 2.13: Update views to pass @detail from PinCard

**Files:**
- Modify: `frontend/src/views/HomeView.vue`
- Modify: `frontend/src/views/SearchView.vue`
- Modify: `frontend/src/views/FavoritesView.vue`

- [ ] **Step 1: Add @detail handler and navigation guard import**

In each file, add to PinCard usage:
```html
@detail="(id) => router.push('/image/' + id)"
```

In each file's script, ensure `useRouter` is already imported (it is in all files).

---

## Module 3: Review System + Review UI

### Task 3.1: Add review columns to schema.sql

**Files:**
- Modify: `backend/src/main/resources/schema.sql`

- [ ] **Step 1: Append**

```sql
ALTER TABLE image ADD COLUMN IF NOT EXISTS status VARCHAR(20) NOT NULL DEFAULT 'PENDING';
ALTER TABLE image ADD COLUMN IF NOT EXISTS review_reason TEXT NULL;
ALTER TABLE image ADD COLUMN IF NOT EXISTS reviewer_id BIGINT UNSIGNED NULL;
ALTER TABLE image ADD COLUMN IF NOT EXISTS review_time DATETIME NULL;
```

### Task 3.2: Update ImageDao for review status

**Files:**
- Modify: `backend/src/main/java/com/example/imageshare/dao/ImageDao.java`

- [ ] **Step 1: Add status filter to findPage**

In `findPage`, change the WHERE clause for keyword to also filter by status:
```java
if (keyword != null && !keyword.isBlank()) {
    sql.append("WHERE status = 'APPROVED' AND (title LIKE ? OR description LIKE ?) ");
} else {
    sql.append("WHERE status = 'APPROVED' ");
}
```

- [ ] **Step 2: Add findByUserId with all statuses (for profile page)**

The existing `findByUserId` method should NOT filter by status — users need to see their own images regardless of status. Add an explicit `WHERE` to `findByUserId` to ensure it doesn't get the status filter. The current query is:
```java
String sql = "SELECT ... FROM image WHERE user_id = ? ORDER BY upload_time DESC";
```
This is fine — no status filter needed here.

- [ ] **Step 3: Add review methods**

```java
public List<Image> findPending(int offset, int limit) {
    String sql = "SELECT image_id, user_id, title, description, image_path, upload_time, view_count, download_count " +
            "FROM image WHERE status = 'PENDING' ORDER BY upload_time ASC LIMIT ? OFFSET ?";
    List<Image> images = new ArrayList<>();
    try (Connection conn = DBUtil.getConnection();
         PreparedStatement ps = conn.prepareStatement(sql)) {
        ps.setInt(1, limit);
        ps.setInt(2, offset);
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                images.add(mapImage(conn, rs, null));
            }
        }
    } catch (SQLException e) {
        throw new RuntimeException("查询待审核图片失败", e);
    }
    return images;
}

public int countPending() {
    String sql = "SELECT COUNT(1) total FROM image WHERE status = 'PENDING'";
    try (Connection conn = DBUtil.getConnection();
         PreparedStatement ps = conn.prepareStatement(sql);
         ResultSet rs = ps.executeQuery()) {
        return rs.next() ? rs.getInt("total") : 0;
    } catch (SQLException e) {
        throw new RuntimeException("计数待审核图片失败", e);
    }
}

public void approveImage(Long imageId, Long reviewerId) {
    String sql = "UPDATE image SET status = 'APPROVED', reviewer_id = ?, review_time = NOW() WHERE image_id = ?";
    try (Connection conn = DBUtil.getConnection();
         PreparedStatement ps = conn.prepareStatement(sql)) {
        ps.setLong(1, reviewerId);
        ps.setLong(2, imageId);
        ps.executeUpdate();
    } catch (SQLException e) {
        throw new RuntimeException("审核通过失败", e);
    }
}

public void rejectImage(Long imageId, Long reviewerId, String reason) {
    String sql = "UPDATE image SET status = 'REJECTED', reviewer_id = ?, review_time = NOW(), review_reason = ? WHERE image_id = ?";
    try (Connection conn = DBUtil.getConnection();
         PreparedStatement ps = conn.prepareStatement(sql)) {
        ps.setLong(1, reviewerId);
        ps.setString(2, reason);
        ps.setLong(3, imageId);
        ps.executeUpdate();
    } catch (SQLException e) {
        throw new RuntimeException("审核拒绝失败", e);
    }
}
```

- [ ] **Step 4: Update mapImage to include review fields**

Add after `image.setDownloadCount(...)`:
```java
try {
    image.setImageStatus(rs.getString("status"));
} catch (SQLException ignored) {}
try {
    image.setReviewReason(rs.getString("review_reason"));
} catch (SQLException ignored) {}
```

- [ ] **Step 5: Update SELECTs to include status, review_reason**

Change the SELECT list in `findPage` from:
```java
"SELECT image_id, user_id, title, description, image_path, upload_time, view_count, download_count "
```
to:
```java
"SELECT image_id, user_id, title, description, image_path, upload_time, view_count, download_count, status, review_reason "
```

Do the same for `findByUserId`, `findByImageIds`.
```

### Task 3.3: Update Image entity with review fields

**Files:**
- Modify: `backend/src/main/java/com/example/imageshare/entity/Image.java`

- [ ] **Step 1: Add fields**

```java
private String imageStatus;
private String reviewReason;
```

Add getters/setters:
```java
public String getImageStatus() { return imageStatus; }
public void setImageStatus(String imageStatus) { this.imageStatus = imageStatus; }
public String getReviewReason() { return reviewReason; }
public void setReviewReason(String reviewReason) { this.reviewReason = reviewReason; }
```

### Task 3.4: Create ReviewResource

**Files:**
- Create: `backend/src/main/java/com/example/imageshare/resource/ReviewResource.java`

- [ ] **Step 1: Write ReviewResource**

```java
package com.example.imageshare.resource;

import com.example.imageshare.dao.ImageDao;
import com.example.imageshare.dto.ReviewRequest;
import com.example.imageshare.entity.Image;
import com.example.imageshare.exception.BusinessException;
import com.example.imageshare.filter.JwtAuthFilter;
import com.example.imageshare.util.JwtUtil;
import io.jsonwebtoken.Claims;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.List;
import java.util.Map;

@Path("/review")
public class ReviewResource {

    private final ImageDao imageDao = new ImageDao();

    @GET
    @Path("/pending")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getPending(@QueryParam("page") Integer page, @QueryParam("pageSize") Integer pageSize) {
        Claims claims = JwtAuthFilter.getCurrentUser();
        if (claims == null || !"REVIEWER".equals(claims.get("role"))) {
            throw new BusinessException(403, "无审核权限");
        }
        int p = page == null ? 1 : page;
        int ps = pageSize == null ? 20 : pageSize;
        int offset = (p - 1) * ps;
        List<Image> records = imageDao.findPending(offset, ps);
        int total = imageDao.countPending();
        return Response.ok(Map.of("page", p, "pageSize", ps, "total", total, "records", records)).build();
    }

    @POST
    @Path("/{imageId}/approve")
    @Produces(MediaType.APPLICATION_JSON)
    public Response approve(@PathParam("imageId") Long imageId) {
        Claims claims = JwtAuthFilter.getCurrentUser();
        if (claims == null || !"REVIEWER".equals(claims.get("role"))) {
            throw new BusinessException(403, "无审核权限");
        }
        imageDao.approveImage(imageId, JwtUtil.getUserId(claims));
        return Response.ok("{\"message\":\"已通过审核\"}").build();
    }

    @POST
    @Path("/{imageId}/reject")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response reject(@PathParam("imageId") Long imageId, ReviewRequest request) {
        Claims claims = JwtAuthFilter.getCurrentUser();
        if (claims == null || !"REVIEWER".equals(claims.get("role"))) {
            throw new BusinessException(403, "无审核权限");
        }
        if (request.getReason() == null || request.getReason().isBlank()) {
            throw new BusinessException(400, "拒绝理由不能为空");
        }
        imageDao.rejectImage(imageId, JwtUtil.getUserId(claims), request.getReason());
        return Response.ok("{\"message\":\"已拒绝\"}").build();
    }
}
```

### Task 3.5: Create ReviewRequest DTO

**Files:**
- Create: `backend/src/main/java/com/example/imageshare/dto/ReviewRequest.java`

- [ ] **Step 1: Write ReviewRequest**

```java
package com.example.imageshare.dto;

public class ReviewRequest {
    private String reason;
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
```

### Task 3.6: Create ReviewView.vue

**Files:**
- Create: `frontend/src/views/ReviewView.vue`

- [ ] **Step 1: Write ReviewView**

```html
<script setup>
import { onMounted, ref } from "vue";
import { useRouter } from "vue-router";
import api, { getUser, isReviewer } from "../services/api";
import { resolveImageUrl } from "../utils/imageUrl";

const router = useRouter();
const me = getUser();
const images = ref([]);
const loading = ref(false);
const rejectReason = ref("");
const rejectingId = ref(null);

const loadPending = async () => {
  if (!isReviewer()) {
    router.push("/home");
    return;
  }
  loading.value = true;
  try {
    const resp = await api.get("/review/pending", { params: { page: 1, pageSize: 50 } });
    images.value = resp.data.records || [];
  } finally {
    loading.value = false;
  }
};

const approve = async (imageId) => {
  await api.post(`/review/${imageId}/approve`);
  images.value = images.value.filter((img) => img.id !== imageId);
};

const openReject = (imageId) => {
  rejectingId.value = imageId;
  rejectReason.value = "";
};

const confirmReject = async () => {
  if (!rejectReason.value.trim()) return;
  await api.post(`/review/${rejectingId.value}/reject`, { reason: rejectReason.value.trim() });
  images.value = images.value.filter((img) => img.id !== rejectingId.value);
  rejectingId.value = null;
};

onMounted(loadPending);
</script>

<template>
  <div class="page-content">
    <h2 class="text-heading-xl" style="margin-bottom: var(--space-xl);">图片审核</h2>
    <p class="text-body-sm text-mute" style="margin-bottom: var(--space-lg);">待审核: {{ images.length }} 张</p>

    <div class="image-grid">
      <article v-for="img in images" :key="img.id" class="pin-card">
        <img :src="resolveImageUrl(img)" :alt="img.title" loading="lazy" />
        <div class="pin-card-body">
          <h4>{{ img.title }}</h4>
          <p>{{ img.description || "暂无描述" }}</p>
          <div class="card-actions" style="justify-content: space-between;">
            <button class="btn btn-primary" @click="approve(img.id)">通过</button>
            <button class="btn btn-secondary" @click="openReject(img.id)">拒绝</button>
          </div>
        </div>
      </article>
    </div>

    <p v-if="!images.length && !loading" class="empty-text">暂无待审核图片</p>

    <!-- Reject modal -->
    <div v-if="rejectingId" class="modal-scrim" @click.self="rejectingId = null">
      <div class="modal-card">
        <h3 class="text-heading-lg" style="margin-bottom: var(--space-lg);">拒绝理由</h3>
        <textarea v-model="rejectReason" class="input-text" placeholder="请输入拒绝理由..."
          style="height: 100px; resize: vertical; margin-bottom: var(--space-md);"></textarea>
        <div class="card-actions" style="justify-content: flex-end; gap: var(--space-sm);">
          <button class="btn btn-secondary" @click="rejectingId = null">取消</button>
          <button class="btn btn-primary" @click="confirmReject">确认拒绝</button>
        </div>
      </div>
    </div>
  </div>
</template>
```

### Task 3.7: Add /review route

**Files:**
- Modify: `frontend/src/router/index.js`

- [ ] **Step 1: Add route**

```javascript
import ReviewView from "../views/ReviewView.vue";
```
```javascript
{ path: "/review", component: ReviewView }
```

### Task 3.8: Update ProfileView with review status

**Files:**
- Modify: `frontend/src/views/ProfileView.vue`

- [ ] **Step 1: Add status badge below each image's download info**

Add after the download count line in the template (around line 116):
```html
<p class="text-caption-sm" style="margin-top: 4px;"
  :style="{ color: img.imageStatus === 'APPROVED' ? 'var(--color-success-deep)' : img.imageStatus === 'REJECTED' ? 'var(--color-error)' : '#b8860b' }">
  {{ img.imageStatus === 'APPROVED' ? '✅ 已通过' : img.imageStatus === 'REJECTED' ? '❌ 已拒绝' : '⏳ 审核中' }}
  <span v-if="img.imageStatus === 'REJECTED' && img.reviewReason" style="cursor: help;" :title="img.reviewReason">💬</span>
</p>
```

---

## Module 4: AI Auto-Tagging (Qwen3.6-flash)

### Task 4.1: Create VisionService

**Files:**
- Create: `backend/src/main/java/com/example/imageshare/service/VisionService.java`

- [ ] **Step 1: Write VisionService**

```java
package com.example.imageshare.service;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Base64;
import java.util.List;
import java.util.Map;

public class VisionService {

    private static final String API_KEY = System.getenv().getOrDefault("VISION_API_KEY", "");
    private static final String API_URL = "https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions";
    private static final String MODEL = "qwen3.6-flash";
    private static final HttpClient client = HttpClient.newHttpClient();
    private static final ObjectMapper mapper = new ObjectMapper();

    public List<String> generateTags(byte[] imageBytes, String contentType) {
        if (API_KEY.isEmpty()) return List.of();
        try {
            String b64 = Base64.getEncoder().encodeToString(imageBytes);
            String dataUri = "data:" + (contentType != null ? contentType : "image/jpeg") + ";base64," + b64;

            Map<String, Object> body = Map.of(
                "model", MODEL,
                "messages", List.of(
                    Map.of("role", "user", "content", List.of(
                        Map.of("type", "image_url", "image_url", Map.of("url", dataUri)),
                        Map.of("type", "text", "text", "请分析这张图片的内容，返回3-8个描述性中文标签，以JSON字符串数组格式返回，例如：[\"风景\",\"日落\",\"海滩\"]。只返回JSON数组，不要其他内容。")
                    ))
                ),
                "max_tokens", 200
            );

            String json = mapper.writeValueAsString(body);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(API_URL))
                    .header("Authorization", "Bearer " + API_KEY)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            Map<String, Object> result = mapper.readValue(response.body(), Map.class);
            List<Map<String, Object>> choices = (List<Map<String, Object>>) result.get("choices");
            if (choices != null && !choices.isEmpty()) {
                Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
                String content = (String) message.get("content");
                content = content.trim();
                if (content.startsWith("```")) {
                    content = content.replaceAll("```json|```", "").trim();
                }
                try {
                    return mapper.readValue(content, List.class);
                } catch (Exception e) {
                    return List.of();
                }
            }
        } catch (Exception e) {
            // AI failure should not block upload
        }
        return List.of();
    }
}
```

### Task 4.2: Add auto-tag endpoint to ImageResource

**Files:**
- Modify: `backend/src/main/java/com/example/imageshare/resource/ImageResource.java`

- [ ] **Step 1: Add auto-tag POST endpoint**

Add import:
```java
import com.example.imageshare.service.VisionService;
```

Add field:
```java
private final VisionService visionService = new VisionService();
```

Add method:
```java
@POST
@Path("/auto-tag")
@Consumes(MediaType.MULTIPART_FORM_DATA)
@Produces(MediaType.APPLICATION_JSON)
public Response autoTag(
        @FormDataParam("file") InputStream fileInputStream,
        @FormDataParam("file") FormDataContentDisposition fileDetail
) {
    if (fileInputStream == null) {
        return Response.status(400).entity("{\"tags\":[]}").build();
    }
    try {
        byte[] bytes = fileInputStream.readAllBytes();
        List<String> tags = visionService.generateTags(bytes, fileDetail.getFileName());
        return Response.ok(Map.of("tags", tags)).build();
    } catch (IOException e) {
        return Response.ok(Map.of("tags", List.of())).build();
    }
}
```

Add import for `java.io.IOException`.

### Task 4.3: Update ProfileView with AI tag button

**Files:**
- Modify: `frontend/src/views/ProfileView.vue`

- [ ] **Step 1: Add AI tag functionality**

Add imports:
```javascript
import api from "../services/api";
```

Add state:
```javascript
const aiLoading = ref(false);
```

Add function:
```javascript
const autoTag = async () => {
  if (!selectedFile.value) return;
  aiLoading.value = true;
  try {
    const formData = new FormData();
    formData.append("file", selectedFile.value);
    const resp = await api.post("/images/auto-tag", formData, {
      headers: { "Content-Type": "multipart/form-data" }
    });
    const tags = resp.data.tags || [];
    for (const tag of tags) {
      if (!form.value.tags.includes(tag)) {
        form.value.tags.push(tag);
      }
    }
  } catch (e) {
    // silently ignore AI failures
  } finally {
    aiLoading.value = false;
  }
};
```

- [ ] **Step 2: Add AI button in template**

Add after the file input in the upload form:
```html
<button type="button" class="btn btn-secondary" :disabled="!selectedFile || aiLoading" @click="autoTag" style="margin-bottom: var(--space-md);">
  {{ aiLoading ? 'AI识别中...' : '🤖 AI 识别标签' }}
</button>
```

### Task 4.4: Update styles for new components

**Files:**
- Modify: `frontend/src/styles.css`

- [ ] **Step 1: Add detail page and review page styles**

Append:
```css
/* ===== Image Detail ===== */
.detail-layout {
  display: flex;
  gap: var(--space-xl);
  margin-bottom: var(--space-section);
}

.detail-image {
  flex: 1;
  min-width: 0;
}

.detail-comments {
  flex: 0 0 360px;
  max-height: 70vh;
  overflow-y: auto;
}

@media (max-width: 768px) {
  .detail-layout {
    flex-direction: column;
  }
  .detail-comments {
    flex: 0 0 auto;
    max-height: none;
  }
}

/* ===== Status Badge ===== */
.status-badge {
  display: inline-block;
  padding: 2px 8px;
  border-radius: var(--rounded-full);
  font-size: var(--font-caption-sm-size);
  font-weight: 500;
}

.status-badge.pending {
  background: #fff3cd;
  color: #856404;
}

.status-badge.approved {
  background: var(--color-success-pale);
  color: var(--color-success-deep);
}

.status-badge.rejected {
  background: #fce4e4;
  color: var(--color-error);
}
```

---

## Verification

After each module:
1. Run `mvn compile` to verify backend compiles
2. Run `npx vite build` to verify frontend compiles
3. Start both servers and test end-to-end with a browser
