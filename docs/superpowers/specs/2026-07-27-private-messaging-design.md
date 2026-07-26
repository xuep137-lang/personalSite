# 私信系统详细设计

## 1. 概述

为个人博客网站实现一对一私信功能。采用 **Spring Boot WebSocket + Vue 3 + Redis** 架构，支持实时消息推送、未读计数、会话管理。

### 1.1 核心需求

- 注册用户之间互发私信
- 实时接收新消息（WebSocket 推送）
- 未读消息计数（Redis 缓存）
- 会话列表（按最后消息时间排序）
- 消息已读/未读状态管理
- 消息内容 XSS 过滤
- 防越权访问

### 1.2 不实现（MVP 范围外）

- 消息队列（RabbitMQ/Kafka）— 单机无需削峰
- Service Worker 离线推送 — 无 PWA 基础设施
- 群聊 / 多人群发
- 消息加密存储 — 个人博客场景不需要
- 文件/图片发送 — 后期扩展

---

## 2. 数据库设计

### 2.1 表结构

**conversation（会话表）**

```sql
CREATE TABLE conversation (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user1_id BIGINT NOT NULL,
    user2_id BIGINT NOT NULL,
    last_message VARCHAR(500) DEFAULT '',
    last_message_at DATETIME DEFAULT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE INDEX idx_user_pair (LEAST(user1_id, user2_id), GREATEST(user1_id, user2_id)),
    INDEX idx_user1 (user1_id, last_message_at DESC),
    INDEX idx_user2 (user2_id, last_message_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

**private_message（消息表）**

```sql
CREATE TABLE private_message (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    conversation_id BIGINT NOT NULL,
    from_user_id BIGINT NOT NULL,
    to_user_id BIGINT NOT NULL,
    content TEXT NOT NULL,
    is_read TINYINT DEFAULT 0,
    is_deleted_by_sender TINYINT DEFAULT 0,
    is_deleted_by_receiver TINYINT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_conversation_time (conversation_id, created_at DESC),
    INDEX idx_receiver_unread (to_user_id, is_read, created_at DESC),
    FOREIGN KEY (conversation_id) REFERENCES conversation(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

### 2.2 设计要点

**为什么联合唯一索引用 LEAST/GREATEST？**
保证 (A, B) 和 (B, A) 视为同一对，防止两人之间创建重复会话。

**为什么不物理删除？**
- 物理删除后另一方看不到历史记录
- 采用"双边逻辑删除"：`is_deleted_by_sender` / `is_deleted_by_receiver`
- 只有当双方都删除且无业务需要时才可物理清理（定时任务）

**联合索引策略：**
- `idx_conversation_time` — 查询会话内消息列表（WHERE conversation_id = ? ORDER BY created_at DESC）
- `idx_receiver_unread` — 查询某用户未读消息数（WHERE to_user_id = ? AND is_read = 0），覆盖索引避免回表

### 2.3 百万级数据扩展策略

- 按 `conversation_id` 做水平分表（`private_message_0` ~ `private_message_15`，hash 取模）
- 冷数据归档：超过 90 天的已读消息迁移到归档表
- 消息内容超 1 万字限制（应用层校验，防刷屏）

---

## 3. API 设计

所有端点前缀 `/api/messages`，需要 JWT 认证。

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /conversations | 会话列表（含未读数、最后消息、对方用户信息） |
| GET | /{conversationId} | 会话消息列表（分页，page + size） |
| POST | /send | 发送消息 → 存 DB → WebSocket 推送 |
| POST | /{conversationId}/read | 标记整个会话已读 → 更新 DB → 更新 Redis |
| GET | /unread-count | 未读消息总数（从 Redis 读取） |

---

## 4. WebSocket 实时通信

### 4.1 架构

```
Browser (Vue 3)                    Spring Boot
     │                                  │
     │──── GET /ws/messages?token=xxx ──│── WebSocketInterceptor (JWT 鉴权)
     │                                  │
     │<──── 101 Switching Protocols ────│
     │                                  │
     │<── {"type":"new_message", ...} ──│── (POST /api/messages/send 后推送)
     │                                  │
     │── {"type":"ping"} ───────────────│── (心跳，30s 间隔)
     │<── {"type":"pong"} ──────────────│
```

### 4.2 鉴权

- 握手时从 URL 参数获取 `?token=xxx`
- `HandshakeInterceptor.beforeHandshake()` 解析 JWT，验证签名和过期
- 验证失败返回 401，拒绝握手
- 验证成功：将 `userId` 存入 `attributes`，后续 session 中可获取

```java
public class WebSocketInterceptor implements HandshakeInterceptor {
    private final JwtService jwtService;

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) {
        String token = extractToken(request.getURI().getQuery());
        try {
            Claims claims = jwtService.parseToken(token);
            attributes.put("userId", Long.valueOf(claims.getSubject()));
            return true;
        } catch (Exception e) {
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return false;
        }
    }
}
```

### 4.3 连接管理

```java
// 维护 userId -> WebSocketSession 映射
private static final ConcurrentHashMap<Long, WebSocketSession> sessions = new ConcurrentHashMap<>();

@Override
public void afterConnectionEstablished(WebSocketSession session) {
    Long userId = (Long) session.getAttributes().get("userId");
    sessions.put(userId, session);
}

@Override
public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
    Long userId = (Long) session.getAttributes().get("userId");
    sessions.remove(userId);
}
```

### 4.4 消息推送

```java
// 发送消息时，如果接收方在线，实时推送
public void pushMessage(Long toUserId, String payload) {
    WebSocketSession session = sessions.get(toUserId);
    if (session != null && session.isOpen()) {
        session.sendMessage(new TextMessage(payload));
    }
}
```

### 4.5 前端 WebSocket Composable

```typescript
// useWebSocket.ts
export function useWebSocket() {
  let ws: WebSocket | null = null
  let pingTimer: number | null = null
  let reconnectTimer: number | null = null
  let reconnectDelay = 1000

  function connect() {
    const token = localStorage.getItem('accessToken')
    ws = new WebSocket(`ws://localhost/ws/messages?token=${token}`)

    ws.onopen = () => {
      reconnectDelay = 1000  // 重置重连间隔
      pingTimer = setInterval(() => ws?.send(JSON.stringify({ type: 'ping' })), 30000)
    }

    ws.onmessage = (e) => {
      const msg = JSON.parse(e.data)
      if (msg.type === 'new_message') handleNewMessage(msg)
      if (msg.type === 'pong') return
    }

    ws.onclose = () => {
      clearInterval(pingTimer!)
      scheduleReconnect()
    }
  }

  function scheduleReconnect() {
    reconnectTimer = setTimeout(() => {
      reconnectDelay = Math.min(reconnectDelay * 1.5, 30000)
      connect()
    }, reconnectDelay) as unknown as number
  }

  function disconnect() {
    clearInterval(pingTimer!)
    clearTimeout(reconnectTimer!)
    ws?.close()
  }

  return { connect, disconnect }
}
```

### 4.6 心跳与重连

- 客户端每 30s 发送 `ping`
- 服务端收到后回复 `pong`
- 如果 60s 内未收到 `pong`，客户端主动断开并重连
- 重连策略：指数退避（1s → 1.5s → 2.25s → ... → 最多 30s）
- 页面切后台时暂停重连，切回前台时立即重连（通过 `document.visibilitychange` 事件）

### 4.7 页面可见性优化

```typescript
document.addEventListener('visibilitychange', () => {
  if (document.visibilityState === 'visible') {
    connect()  // 回到前台，立即建立连接
  } else {
    disconnect()  // 切到后台，断开连接（省资源）
  }
})
```

---

## 5. 未读计数（Redis）

### 5.1 设计

每个用户一个 Redis Hash，key: `unread:{userId}`，field: `conversationId`，value: 未读数。

```
HSET unread:1 101 3   # 用户1在会话101中有3条未读
HSET unread:1 102 1   # 用户1在会话102中有1条未读
```

获取总未读数：`HGETALL unread:1` 后累加。

**操作流程：**
- 发送消息 → `HINCRBY unread:{toUserId} {conversationId} 1`
- 读取会话 → `HSET unread:{userId} {conversationId} 0`
- 每次读未读数后，异步对比 DB 做一致性校验（防止 Redis 和 DB 不一致）

### 5.2 防缓存击穿

未读数不需要防击穿——不存在"大量请求同时查不存在的数据"的场景。每个用户只查自己的未读数，天然隔离。

但如果 Redis 宕机，fallback：
- 直接查 DB：`SELECT COUNT(*) FROM private_message WHERE to_user_id = ? AND is_read = 0`
- Redis 恢复后重新加载全量未读数

---

## 6. 安全

### 6.1 XSS 过滤

后端存储前对消息内容做 HTML 转义：

```java
public String sanitize(String input) {
    return HtmlUtils.htmlEscape(input);  // Spring 内置
}
```

前端渲染时用 `v-text` 而非 `v-html`，防止任何 HTML 注入。

### 6.2 越权防护

- 发送消息：校验 `from_user_id` 必须等于当前登录用户
- 读取会话：校验当前用户必须是 `user1_id` 或 `user2_id`
- WebSocket 推送：只推送给消息的 `to_user_id`，不广播

```java
// 查询会话前校验
Conversation conv = conversationMapper.selectById(conversationId);
if (!conv.getUser1Id().equals(currentUserId) && !conv.getUser2Id().equals(currentUserId)) {
    throw new BusinessException(403, "无权访问该会话");
}
```

### 6.3 防刷接口

用 Redis 限流，同一用户每秒最多发 3 条消息：

```java
String key = "rate:msg:" + userId;
Long count = redisTemplate.opsForValue().increment(key);
if (count == 1) redisTemplate.expire(key, 1, TimeUnit.SECONDS);
if (count > 3) throw new BusinessException(429, "发送过于频繁");
```

---

## 7. 前端界面

### 7.1 MessagesPage 布局

```
┌──────────────────────────────────────────────┐
│  私信                              [未读角标] │
├──────────────┬───────────────────────────────┤
│ 会话列表(280)│     消息区域(flex:1)          │
│              │                               │
│ ○ 张三      │   ┌─────────────────────┐     │
│   你好...    │   │ 张三: 你好，请教...  │     │
│   3条未读    │   └─────────────────────┘     │
│              │        ┌──────────────────┐   │
│ ● 李四      │        │ 我: 没问题...     │   │
│   谢谢...    │        └──────────────────┘   │
│              │                               │
│              │  ┌─────────────────────────┐  │
│              │  │ 输入消息...       [发送] │  │
│              │  └─────────────────────────┘  │
└──────────────┴───────────────────────────────┘
```

### 7.2 路由与入口

- 路由：`/messages` 和 `/messages/:conversationId`（选中的会话）
- 入口：TopBar 用户下拉菜单中增加"私信"项，带未读角标
- WebSocket 连接在 MessagesPage `onMounted` 时建立，`onUnmounted` 时断开

---

## 8. 部署影响

- `spring-boot-starter-websocket` 新增依赖
- MySQL migration 新增 2 张表
- Redis 新增 Hash key `unread:{userId}`
- Nginx 需要添加 WebSocket 代理配置（`Upgrade` / `Connection` headers）
- 前端 `/messages` 路由新增

---
