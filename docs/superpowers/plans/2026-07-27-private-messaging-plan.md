# 私信系统实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task.

**Goal:** 实现一对一实时私信功能（WebSocket + Redis + 会话模型）

**Architecture:** Spring Boot WebSocket 推送 + REST API 存储 + Redis 未读计数 + Vue 3 消息界面

**Tech Stack:** Spring Boot 3 WebSocket, MyBatis-Plus, Redis, Vue 3 + Pinia

---

## 文件结构

```
main-app/
├── pom.xml                          # 修改：加 spring-boot-starter-websocket
├── src/main/
│   ├── resources/db/migration.sql    # 修改：加 conversation、private_message 建表
│   ├── java/com/yoursite/
│   │   ├── config/
│   │   │   ├── WebSocketConfig.java         # 新建
│   │   │   └── WebSocketInterceptor.java    # 新建
│   │   ├── entity/
│   │   │   ├── Conversation.java            # 新建
│   │   │   └── PrivateMessage.java          # 新建
│   │   ├── mapper/
│   │   │   ├── ConversationMapper.java      # 新建
│   │   │   └── PrivateMessageMapper.java    # 新建
│   │   ├── service/
│   │   │   └── MessageService.java          # 新建
│   │   ├── controller/
│   │   │   └── MessageController.java       # 新建
│   │   └── websocket/
│   │       └── ChatWebSocketHandler.java    # 新建
│   ├── dto/
│   │   ├── SendMessageRequest.java          # 新建
│   │   ├── ConversationVO.java              # 新建
│   │   └── MessageVO.java                   # 新建

frontend/src/
├── api/messages.ts                   # 新建
├── composables/useWebSocket.ts       # 新建
├── stores/messages.ts                # 新建
├── views/MessagesPage.vue            # 新建（含会话列表+聊天区域）
├── components/MessageBubble.vue      # 新建
├── router/index.ts                   # 修改：加 /messages 路由
└── components/TopBar.vue             # 修改：加私信入口+未读角标

nginx/nginx-local.conf                # 修改：加 WebSocket 代理
docker-compose.yml                    # 检查不需要改动
```

---

### Task 1: 数据库迁移

- Create: migration SQL for conversation + private_message
- Modify: E:/ccProjects/aliyun_project/main-app/src/main/resources/db/migration.sql

- [ ] **Step 1: 追加建表 SQL**

```sql
CREATE TABLE IF NOT EXISTS conversation (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user1_id BIGINT NOT NULL,
    user2_id BIGINT NOT NULL,
    last_message VARCHAR(500) DEFAULT '',
    last_message_at DATETIME DEFAULT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE INDEX idx_user_pair (LEAST(user1_id, user2_id), GREATEST(user1_id, user2_id)),
    INDEX idx_user1_time (user1_id, last_message_at DESC),
    INDEX idx_user2_time (user2_id, last_message_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS private_message (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    conversation_id BIGINT NOT NULL,
    from_user_id BIGINT NOT NULL,
    to_user_id BIGINT NOT NULL,
    content TEXT NOT NULL,
    is_read TINYINT DEFAULT 0,
    is_deleted_by_sender TINYINT DEFAULT 0,
    is_deleted_by_receiver TINYINT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_conv_time (conversation_id, created_at DESC),
    INDEX idx_receiver_unread (to_user_id, is_read, created_at DESC),
    FOREIGN KEY (conversation_id) REFERENCES conversation(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

- [ ] **Step 2: 执行迁移**

```bash
cat E:/ccProjects/aliyun_project/main-app/src/main/resources/db/migration.sql | docker exec -i aliyun_project-mysql-1 mysql -uroot -proot123 personal_site
```

- [ ] **Step 3: 验证表结构**

```bash
docker exec aliyun_project-mysql-1 mysql -uroot -proot123 personal_site -e "SHOW CREATE TABLE conversation\G SHOW CREATE TABLE private_message\G"
```

- [ ] **Step 4: Commit**

```bash
cd E:/ccProjects/aliyun_project
git add main-app/src/main/resources/db/migration.sql
git commit -m "feat: add conversation and private_message tables for messaging"
```

---

### Task 2: WebSocket 依赖与配置

- Modify: `main-app/pom.xml`
- Create: `main-app/src/main/java/com/yoursite/config/WebSocketConfig.java`
- Create: `main-app/src/main/java/com/yoursite/config/WebSocketInterceptor.java`

- [ ] **Step 1: 加 WebSocket 依赖到 pom.xml**

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-websocket</artifactId>
</dependency>
```

- [ ] **Step 2: 创建 WebSocketConfig.java**

```java
package com.yoursite.config;

import com.yoursite.websocket.ChatWebSocketHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final ChatWebSocketHandler handler;
    private final WebSocketInterceptor interceptor;

    public WebSocketConfig(ChatWebSocketHandler handler, WebSocketInterceptor interceptor) {
        this.handler = handler;
        this.interceptor = interceptor;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(handler, "/ws/messages")
                .setAllowedOrigins("*")
                .addInterceptors(interceptor);
    }
}
```

- [ ] **Step 3: 创建 WebSocketInterceptor.java**

```java
package com.yoursite.config;

import com.yoursite.service.JwtService;
import io.jsonwebtoken.Claims;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

@Component
public class WebSocketInterceptor implements HandshakeInterceptor {

    private final JwtService jwtService;

    public WebSocketInterceptor(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) {
        String query = request.getURI().getQuery();
        if (query == null) { response.setStatusCode(HttpStatus.UNAUTHORIZED); return false; }
        String token = null;
        for (String param : query.split("&")) {
            if (param.startsWith("token=")) { token = param.substring(6); break; }
        }
        if (token == null) { response.setStatusCode(HttpStatus.UNAUTHORIZED); return false; }
        try {
            Claims claims = jwtService.parseToken(token);
            attributes.put("userId", Long.valueOf(claims.getSubject()));
            return true;
        } catch (Exception e) {
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return false;
        }
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, Exception exception) {}
}
```

- [ ] **Step 4: Commit**

```bash
git add main-app/pom.xml main-app/src/main/java/com/yoursite/config/WebSocketConfig.java main-app/src/main/java/com/yoursite/config/WebSocketInterceptor.java
git commit -m "feat: add WebSocket dependency, config, and JWT handshake interceptor"
```

---

### Task 3: WebSocket Handler

- Create: `main-app/src/main/java/com/yoursite/websocket/ChatWebSocketHandler.java`

```java
package com.yoursite.websocket;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.concurrent.ConcurrentHashMap;

@Component
public class ChatWebSocketHandler extends TextWebSocketHandler {

    private static final ConcurrentHashMap<Long, WebSocketSession> sessions = new ConcurrentHashMap<>();

    public static boolean isOnline(Long userId) { return sessions.containsKey(userId); }

    public static void pushToUser(Long userId, String message) {
        WebSocketSession session = sessions.get(userId);
        if (session != null && session.isOpen()) {
            try { session.sendMessage(new TextMessage(message)); } catch (Exception ignored) {}
        }
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        Long userId = (Long) session.getAttributes().get("userId");
        if (userId != null) sessions.put(userId, session);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        String payload = message.getPayload();
        if (payload.contains("\"type\":\"ping\"")) {
            try { session.sendMessage(new TextMessage("{\"type\":\"pong\"}")); } catch (Exception ignored) {}
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Long userId = (Long) session.getAttributes().get("userId");
        if (userId != null) sessions.remove(userId);
    }
}
```

- [ ] **Commit**

```bash
git add main-app/src/main/java/com/yoursite/websocket/ChatWebSocketHandler.java
git commit -m "feat: add WebSocket handler with session pool, push, and ping/pong"
```

---

### Task 4: Entity + Mapper

- Create: `main-app/src/main/java/com/yoursite/entity/Conversation.java`
- Create: `main-app/src/main/java/com/yoursite/entity/PrivateMessage.java`
- Create: `main-app/src/main/java/com/yoursite/mapper/ConversationMapper.java`
- Create: `main-app/src/main/java/com/yoursite/mapper/PrivateMessageMapper.java`

- [ ] **Step 1: Conversation entity**

```java
package com.yoursite.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("conversation")
public class Conversation {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long user1Id;
    private Long user2Id;
    private String lastMessage;
    private LocalDateTime lastMessageAt;
    private LocalDateTime createdAt;
}
```

- [ ] **Step 2: PrivateMessage entity**

```java
package com.yoursite.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("private_message")
public class PrivateMessage {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long conversationId;
    private Long fromUserId;
    private Long toUserId;
    private String content;
    private Integer isRead;
    private Integer isDeletedBySender;
    private Integer isDeletedByReceiver;
    private LocalDateTime createdAt;
}
```

- [ ] **Step 3: Mappers**

`ConversationMapper.java`:
```java
package com.yoursite.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yoursite.entity.Conversation;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ConversationMapper extends BaseMapper<Conversation> {
}
```

`PrivateMessageMapper.java`:
```java
package com.yoursite.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yoursite.entity.PrivateMessage;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PrivateMessageMapper extends BaseMapper<PrivateMessage> {
}
```

- [ ] **Step 4: Commit**

```bash
git add main-app/src/main/java/com/yoursite/entity/Conversation.java main-app/src/main/java/com/yoursite/entity/PrivateMessage.java main-app/src/main/java/com/yoursite/mapper/ConversationMapper.java main-app/src/main/java/com/yoursite/mapper/PrivateMessageMapper.java
git commit -m "feat: add Conversation and PrivateMessage entities with MyBatis-Plus mappers"
```

---

### Task 5: DTOs

- Create: `main-app/src/main/java/com/yoursite/dto/SendMessageRequest.java`
- Create: `main-app/src/main/java/com/yoursite/dto/ConversationVO.java`
- Create: `main-app/src/main/java/com/yoursite/dto/MessageVO.java`

```java
// SendMessageRequest.java
package com.yoursite.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SendMessageRequest {
    @NotNull
    private Long toUserId;
    @NotBlank
    private String content;
}
```

```java
// ConversationVO.java
package com.yoursite.dto;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Builder
public class ConversationVO {
    private Long conversationId;
    private Long otherUserId;
    private String otherUsername;
    private String otherAvatarUrl;
    private String lastMessage;
    private LocalDateTime lastMessageAt;
    private int unreadCount;
}
```

```java
// MessageVO.java
package com.yoursite.dto;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Builder
public class MessageVO {
    private Long id;
    private Long fromUserId;
    private String fromUsername;
    private String fromAvatarUrl;
    private String content;
    private int isRead;
    private LocalDateTime createdAt;
    private boolean isMine;
}
```

- [ ] **Commit**

```bash
git add main-app/src/main/java/com/yoursite/dto/SendMessageRequest.java main-app/src/main/java/com/yoursite/dto/ConversationVO.java main-app/src/main/java/com/yoursite/dto/MessageVO.java
git commit -m "feat: add messaging DTOs"
```

---

### Task 6: MessageService

- Create: `main-app/src/main/java/com/yoursite/service/MessageService.java`

```java
package com.yoursite.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yoursite.dto.ConversationVO;
import com.yoursite.dto.MessageVO;
import com.yoursite.dto.SendMessageRequest;
import com.yoursite.entity.Conversation;
import com.yoursite.entity.PrivateMessage;
import com.yoursite.entity.User;
import com.yoursite.mapper.ConversationMapper;
import com.yoursite.mapper.PrivateMessageMapper;
import com.yoursite.mapper.UserMapper;
import com.yoursite.websocket.ChatWebSocketHandler;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class MessageService {

    private final ConversationMapper convMapper;
    private final PrivateMessageMapper msgMapper;
    private final UserMapper userMapper;
    private final StringRedisTemplate redis;

    public MessageService(ConversationMapper convMapper, PrivateMessageMapper msgMapper,
                          UserMapper userMapper, StringRedisTemplate redis) {
        this.convMapper = convMapper;
        this.msgMapper = msgMapper;
        this.userMapper = userMapper;
        this.redis = redis;
    }

    public List<ConversationVO> listConversations(Long userId) {
        List<Conversation> convs = convMapper.selectList(new LambdaQueryWrapper<Conversation>()
                .and(w -> w.eq(Conversation::getUser1Id, userId).or().eq(Conversation::getUser2Id, userId))
                .orderByDesc(Conversation::getLastMessageAt));
        List<ConversationVO> result = new ArrayList<>();
        for (Conversation c : convs) {
            Long otherId = c.getUser1Id().equals(userId) ? c.getUser2Id() : c.getUser1Id();
            User other = userMapper.selectById(otherId);
            String unreadKey = "unread:" + userId;
            Object unreadObj = redis.opsForHash().get(unreadKey, c.getId().toString());
            int unread = unreadObj != null ? Integer.parseInt(unreadObj.toString()) : 0;
            result.add(ConversationVO.builder()
                    .conversationId(c.getId()).otherUserId(otherId)
                    .otherUsername(other != null ? other.getUsername() : "")
                    .otherAvatarUrl(other != null ? other.getAvatarUrl() : "")
                    .lastMessage(c.getLastMessage()).lastMessageAt(c.getLastMessageAt())
                    .unreadCount(unread).build());
        }
        return result;
    }

    public IPage<MessageVO> listMessages(Long conversationId, int page, int size, Long currentUserId) {
        Page<PrivateMessage> pageReq = new Page<>(page, size);
        IPage<PrivateMessage> result = msgMapper.selectPage(pageReq,
                new LambdaQueryWrapper<PrivateMessage>()
                        .eq(PrivateMessage::getConversationId, conversationId)
                        .orderByDesc(PrivateMessage::getCreatedAt));
        Set<Long> userIds = new HashSet<>();
        for (PrivateMessage m : result.getRecords()) {
            userIds.add(m.getFromUserId());
        }
        Map<Long, User> userMap = userIds.isEmpty() ? new HashMap<>()
                : userMapper.selectBatchIds(userIds).stream().collect(Collectors.toMap(User::getId, u -> u));
        return result.convert(m -> {
            User u = userMap.get(m.getFromUserId());
            return MessageVO.builder().id(m.getId()).fromUserId(m.getFromUserId())
                    .fromUsername(u != null ? u.getUsername() : "").fromAvatarUrl(u != null ? u.getAvatarUrl() : "")
                    .content(m.getContent()).isRead(m.getIsRead()).createdAt(m.getCreatedAt())
                    .isMine(m.getFromUserId().equals(currentUserId)).build();
        });
    }

    public MessageVO sendMessage(Long fromUserId, SendMessageRequest req) {
        String content = HtmlUtils.htmlEscape(req.getContent().trim());
        // find or create conversation
        Long a = Math.min(fromUserId, req.getToUserId());
        Long b = Math.max(fromUserId, req.getToUserId());
        Conversation conv = convMapper.selectOne(new LambdaQueryWrapper<Conversation>()
                .eq(Conversation::getUser1Id, a).eq(Conversation::getUser2Id, b));
        if (conv == null) {
            conv = new Conversation();
            conv.setUser1Id(a); conv.setUser2Id(b);
            convMapper.insert(conv);
        }
        // insert message
        PrivateMessage msg = new PrivateMessage();
        msg.setConversationId(conv.getId()); msg.setFromUserId(fromUserId);
        msg.setToUserId(req.getToUserId()); msg.setContent(content);
        msgMapper.insert(msg);
        // update conversation
        conv.setLastMessage(content.length() > 100 ? content.substring(0, 100) : content);
        conv.setLastMessageAt(msg.getCreatedAt());
        convMapper.updateById(conv);
        // redis unread
        redis.opsForHash().increment("unread:" + req.getToUserId(), conv.getId().toString(), 1L);
        // push via WebSocket
        String push = String.format("{\"type\":\"new_message\",\"conversationId\":%d,\"fromUserId\":%d,\"content\":\"%s\"}",
                conv.getId(), fromUserId, content);
        ChatWebSocketHandler.pushToUser(req.getToUserId(), push);
        // return VO
        User fromUser = userMapper.selectById(fromUserId);
        return MessageVO.builder().id(msg.getId()).fromUserId(fromUserId)
                .fromUsername(fromUser != null ? fromUser.getUsername() : "")
                .fromAvatarUrl(fromUser != null ? fromUser.getAvatarUrl() : "")
                .content(content).isRead(0).createdAt(msg.getCreatedAt()).isMine(true).build();
    }

    public void markRead(Long conversationId, Long userId) {
        msgMapper.update(null, new LambdaQueryWrapper<PrivateMessage>()
                .eq(PrivateMessage::getConversationId, conversationId)
                .eq(PrivateMessage::getToUserId, userId)
                .eq(PrivateMessage::getIsRead, 0)
                .set(PrivateMessage::getIsRead, 1));
        redis.opsForHash().put("unread:" + userId, conversationId.toString(), "0");
    }

    public int getUnreadCount(Long userId) {
        Map<Object, Object> map = redis.opsForHash().entries("unread:" + userId);
        return map.values().stream().mapToInt(v -> Integer.parseInt(v.toString())).sum();
    }
}
```

- [ ] **Commit**

```bash
git add main-app/src/main/java/com/yoursite/service/MessageService.java
git commit -m "feat: add MessageService — conversations, messages, send with WebSocket push, Redis unread"
```

---

### Task 7: MessageController

- Create: `main-app/src/main/java/com/yoursite/controller/MessageController.java`

```java
package com.yoursite.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yoursite.dto.*;
import com.yoursite.service.MessageService;
import jakarta.validation.Valid;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/messages")
public class MessageController {

    private final MessageService messageService;
    private final StringRedisTemplate redis;

    public MessageController(MessageService messageService, StringRedisTemplate redis) {
        this.messageService = messageService;
        this.redis = redis;
    }

    @GetMapping("/conversations")
    public ApiResponse<List<ConversationVO>> conversations(@AuthenticationPrincipal Long userId) {
        return ApiResponse.success(messageService.listConversations(userId));
    }

    @GetMapping("/{conversationId}")
    public ApiResponse<IPage<MessageVO>> messages(@PathVariable Long conversationId,
            @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "30") int size,
            @AuthenticationPrincipal Long userId) {
        return ApiResponse.success(messageService.listMessages(conversationId, page, size, userId));
    }

    @PostMapping("/send")
    public ApiResponse<MessageVO> send(@Valid @RequestBody SendMessageRequest req,
            @AuthenticationPrincipal Long userId) {
        // rate limit: 5 msg/sec
        String rateKey = "rate:msg:" + userId;
        Long count = redis.opsForValue().increment(rateKey);
        if (count == 1) redis.expire(rateKey, java.time.Duration.ofSeconds(1));
        if (count > 5) return ApiResponse.error(429, "发送过于频繁");

        return ApiResponse.success(messageService.sendMessage(userId, req));
    }

    @PostMapping("/{conversationId}/read")
    public ApiResponse<Void> markRead(@PathVariable Long conversationId, @AuthenticationPrincipal Long userId) {
        messageService.markRead(conversationId, userId);
        return ApiResponse.success(null);
    }

    @GetMapping("/unread-count")
    public ApiResponse<Map<String, Integer>> unreadCount(@AuthenticationPrincipal Long userId) {
        return ApiResponse.success(Map.of("count", messageService.getUnreadCount(userId)));
    }
}
```

- [ ] **Commit**

```bash
git add main-app/src/main/java/com/yoursite/controller/MessageController.java
git commit -m "feat: add MessageController with rate limiting"
```

---

### Task 8: Nginx WebSocket 代理

- Modify: `E:/ccProjects/aliyun_project/nginx/nginx-local.conf`

在 `server { }` 块内，`location /api/` 之前添加：

```nginx
# WebSocket for messaging
location /ws/ {
    proxy_pass http://host.docker.internal:8080;
    proxy_http_version 1.1;
    proxy_set_header Upgrade $http_upgrade;
    proxy_set_header Connection "upgrade";
    proxy_set_header Host $host;
    proxy_set_header X-Real-IP $remote_addr;
    proxy_read_timeout 3600s;
    proxy_send_timeout 3600s;
}
```

- [ ] **重启 Nginx**

```bash
docker compose restart nginx
```

- [ ] **Commit**

```bash
git add nginx/nginx-local.conf
git commit -m "feat: add WebSocket proxy to nginx config"
```

---

### Task 9: 前端 API 层 + Store

- Create: `frontend/src/api/messages.ts`
- Create: `frontend/src/stores/messages.ts`
- Create: `frontend/src/composables/useWebSocket.ts`

**messages.ts:**
```typescript
import api from './axios'

export const messageApi = {
  conversations: () => api.get('/messages/conversations'),
  messages: (convId: number, page = 1, size = 30) => api.get(`/messages/${convId}`, { params: { page, size } }),
  send: (data: { toUserId: number; content: string }) => api.post('/messages/send', data),
  markRead: (convId: number) => api.post(`/messages/${convId}/read`),
  unreadCount: () => api.get('/messages/unread-count'),
}
```

**messages.ts (Pinia store):**
```typescript
import { defineStore } from 'pinia'
import { ref } from 'vue'
import { messageApi } from '@/api/messages'

export const useMessageStore = defineStore('messages', () => {
  const conversations = ref<any[]>([])
  const currentMessages = ref<any[]>([])
  const unreadTotal = ref(0)
  const activeConversationId = ref<number | null>(null)

  async function loadConversations() {
    const res = await messageApi.conversations()
    conversations.value = res.data.data
    unreadTotal.value = conversations.value.reduce((s: number, c: any) => s + c.unreadCount, 0)
  }

  async function loadMessages(convId: number, page = 1) {
    activeConversationId.value = convId
    const res = await messageApi.messages(convId, page)
    currentMessages.value = res.data.data.records.reverse()
  }

  async function sendMessage(toUserId: number, content: string) {
    const res = await messageApi.send({ toUserId, content })
    currentMessages.value.push(res.data.data)
    return res.data.data
  }

  function handleWebSocketMessage(msg: any) {
    if (msg.type === 'new_message') {
      loadConversations()
      if (activeConversationId.value === msg.conversationId) {
        loadMessages(msg.conversationId)
      }
    }
  }

  async function markRead(convId: number) {
    await messageApi.markRead(convId)
    loadConversations()
  }

  return { conversations, currentMessages, unreadTotal, activeConversationId, loadConversations, loadMessages, sendMessage, handleWebSocketMessage, markRead }
})
```

**useWebSocket.ts:**
```typescript
import { onMounted, onUnmounted } from 'vue'
import { useMessageStore } from '@/stores/messages'

export function useWebSocket() {
  const store = useMessageStore()
  let ws: WebSocket | null = null
  let pingTimer: ReturnType<typeof setInterval> | null = null
  let reconnectTimer: ReturnType<typeof setTimeout> | null = null
  let delay = 1000

  function connect() {
    const token = localStorage.getItem('accessToken')
    if (!token) return
    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
    ws = new WebSocket(`${protocol}//${window.location.host}/ws/messages?token=${token}`)

    ws.onopen = () => {
      delay = 1000
      pingTimer = setInterval(() => {
        if (ws?.readyState === WebSocket.OPEN) ws.send(JSON.stringify({ type: 'ping' }))
      }, 30000)
    }

    ws.onmessage = (e) => {
      try { store.handleWebSocketMessage(JSON.parse(e.data)) } catch {}
    }

    ws.onclose = () => {
      clearInterval(pingTimer!)
      reconnectTimer = setTimeout(() => { delay = Math.min(delay * 1.5, 30000); connect() }, delay)
    }
  }

  function disconnect() {
    clearInterval(pingTimer!)
    clearTimeout(reconnectTimer!)
    ws?.close()
    ws = null
  }

  document.addEventListener('visibilitychange', () => {
    if (document.visibilityState === 'visible') connect()
    else disconnect()
  })

  onMounted(() => connect())
  onUnmounted(() => disconnect())
}
```

- [ ] **Commit**

```bash
git add frontend/src/api/messages.ts frontend/src/stores/messages.ts frontend/src/composables/useWebSocket.ts
git commit -m "feat: add messaging API layer, Pinia store, and WebSocket composable"
```

---

### Task 10: MessagesPage 前端页面

- Create: `frontend/src/views/MessagesPage.vue`
- Create: `frontend/src/components/MessageBubble.vue`
- Modify: `frontend/src/router/index.ts`

**MessageBubble.vue:**
```vue
<template>
  <div :class="['bubble', msg.isMine ? 'bubble-mine' : 'bubble-other']">
    <UserAvatar v-if="!msg.isMine" :username="msg.fromUsername" :src="msg.fromAvatarUrl" :size="28" />
    <div :class="['bubble-content', msg.isMine ? 'bubble-content-mine' : 'bubble-content-other']">
      <span v-if="!msg.isMine" class="bubble-name">{{ msg.fromUsername }}</span>
      <p class="bubble-text">{{ msg.content }}</p>
      <span class="bubble-time">{{ formatTime(msg.createdAt) }}</span>
    </div>
    <UserAvatar v-if="msg.isMine" :username="msg.fromUsername" :src="msg.fromAvatarUrl" :size="28" />
  </div>
</template>

<script setup lang="ts">
import UserAvatar from '@/components/UserAvatar.vue'
defineProps<{ msg: any }>()
function formatTime(d: string) { return new Date(d).toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' }) }
</script>

<style scoped>
.bubble { display: flex; gap: 8px; align-items: flex-start; margin-bottom: var(--space-md); }
.bubble-mine { flex-direction: row-reverse; }
.bubble-content { max-width: 60%; }
.bubble-content-mine { text-align: right; }
.bubble-content-other { text-align: left; }
.bubble-name { font-size: 12px; color: var(--muted); display: block; margin-bottom: 2px; }
.bubble-text { display: inline-block; padding: 10px 14px; border-radius: var(--radius-md); font-size: var(--text-body); line-height: 1.5; white-space: pre-wrap; word-break: break-word; }
.bubble-content-mine .bubble-text { background: var(--ink); color: #fff; border-bottom-right-radius: 4px; }
.bubble-content-other .bubble-text { background: var(--surface-soft); color: var(--body); border: 1px solid var(--hairline); border-bottom-left-radius: 4px; }
.bubble-time { font-size: 11px; color: var(--muted); display: block; margin-top: 2px; }
</style>
```

**MessagesPage.vue:**
```vue
<template>
  <div class="messages-page">
    <div class="msg-sidebar">
      <h3>私信</h3>
      <div class="conv-list">
        <div v-for="c in store.conversations" :key="c.conversationId"
             :class="['conv-item', { active: store.activeConversationId === c.conversationId }]"
             @click="selectConv(c)">
          <UserAvatar :username="c.otherUsername" :src="c.otherAvatarUrl" :size="40" />
          <div class="conv-info">
            <div class="conv-top">
              <span class="conv-name">{{ c.otherUsername }}</span>
              <span class="conv-time">{{ formatTime(c.lastMessageAt) }}</span>
            </div>
            <div class="conv-bottom">
              <span class="conv-last">{{ c.lastMessage }}</span>
              <span v-if="c.unreadCount > 0" class="conv-badge">{{ c.unreadCount }}</span>
            </div>
          </div>
        </div>
      </div>
    </div>
    <div class="msg-chat">
      <div v-if="!store.activeConversationId" class="chat-empty">
        <p class="text-muted">选择一个会话开始聊天</p>
      </div>
      <template v-else>
        <div class="chat-messages" ref="chatRef">
          <MessageBubble v-for="m in store.currentMessages" :key="m.id" :msg="m" />
        </div>
        <div class="chat-input">
          <textarea v-model="inputText" class="input-text" rows="2" placeholder="输入消息... (Enter 发送, Shift+Enter 换行)"
                    @keydown.enter.exact.prevent="doSend"></textarea>
          <button class="btn-primary" style="height:44px;padding:0 20px;" @click="doSend">发送</button>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, watch, nextTick } from 'vue'
import { useMessageStore } from '@/stores/messages'
import { useWebSocket } from '@/composables/useWebSocket'
import UserAvatar from '@/components/UserAvatar.vue'
import MessageBubble from '@/components/MessageBubble.vue'

useWebSocket()
const store = useMessageStore()
const inputText = ref('')
const chatRef = ref<HTMLElement>()

store.loadConversations()

async function selectConv(c: any) {
  await store.loadMessages(c.conversationId)
  store.markRead(c.conversationId)
  nextTick(() => { if (chatRef.value) chatRef.value.scrollTop = chatRef.value.scrollHeight })
}

async function doSend() {
  if (!inputText.value.trim() || !store.activeConversationId) return
  const conv = store.conversations.find(c => c.conversationId === store.activeConversationId)
  if (!conv) return
  await store.sendMessage(conv.otherUserId, inputText.value)
  inputText.value = ''
  nextTick(() => { if (chatRef.value) chatRef.value.scrollTop = chatRef.value.scrollHeight })
}

watch(() => store.currentMessages.length, () => {
  nextTick(() => { if (chatRef.value) chatRef.value.scrollTop = chatRef.value.scrollHeight })
})

function formatTime(d: string | null) {
  if (!d) return ''
  return new Date(d).toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}
</script>

<style scoped>
.messages-page { display: flex; height: calc(100vh - 64px); max-width: 1000px; margin: 0 auto; }
.msg-sidebar { width: 280px; border-right: 1px solid var(--hairline); display: flex; flex-direction: column; }
.msg-sidebar h3 { padding: var(--space-lg); border-bottom: 1px solid var(--hairline); }
.conv-list { flex: 1; overflow-y: auto; }
.conv-item { display: flex; gap: var(--space-sm); padding: var(--space-md) var(--space-lg); cursor: pointer; border-bottom: 1px solid var(--hairline); }
.conv-item:hover, .conv-item.active { background: var(--surface-soft); }
.conv-info { flex: 1; min-width: 0; }
.conv-top { display: flex; justify-content: space-between; margin-bottom: 2px; }
.conv-name { font-weight: 600; font-size: 14px; color: var(--ink); }
.conv-time { font-size: 11px; color: var(--muted); }
.conv-bottom { display: flex; justify-content: space-between; align-items: center; }
.conv-last { font-size: 13px; color: var(--muted); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; max-width: 160px; }
.conv-badge { background: var(--coral); color: #fff; font-size: 11px; font-weight: 600; min-width: 18px; height: 18px; border-radius: 9px; display: flex; align-items: center; justify-content: center; padding: 0 5px; }

.msg-chat { flex: 1; display: flex; flex-direction: column; }
.chat-empty { flex: 1; display: flex; align-items: center; justify-content: center; }
.chat-messages { flex: 1; overflow-y: auto; padding: var(--space-lg); }
.chat-input { display: flex; gap: var(--space-sm); padding: var(--space-md); border-top: 1px solid var(--hairline); align-items: flex-end; }
.chat-input textarea { flex: 1; }
</style>
```

**路由修改** — 在 `frontend/src/router/index.ts` 的 routes 数组中添加：
```typescript
{ path: '/messages', name: 'messages', component: () => import('@/views/MessagesPage.vue'), meta: { requiresAuth: true } },
{ path: '/messages/:conversationId', name: 'messages-conv', component: () => import('@/views/MessagesPage.vue'), meta: { requiresAuth: true } },
```

- [ ] **Commit**

```bash
git add frontend/src/views/MessagesPage.vue frontend/src/components/MessageBubble.vue frontend/src/router/index.ts
git commit -m "feat: add MessagesPage with conversation list, chat bubbles, and WebSocket integration"
```

---

### Task 11: TopBar 未读角标

- Modify: `frontend/src/components/TopBar.vue`

在"写博客"按钮和用户菜单之间加私信入口：

```vue
<router-link to="/messages" class="msg-entry" v-if="auth.isLoggedIn">
  <svg width="20" height="20" viewBox="0 0 20 20"><path d="M2 5a2 2 0 012-2h12a2 2 0 012 2v8a2 2 0 01-2 2H7l-4 4V5z" stroke="currentColor" stroke-width="1.5" fill="none"/></svg>
  <span v-if="unreadTotal > 0" class="msg-badge">{{ unreadTotal > 99 ? '99+' : unreadTotal }}</span>
</router-link>
```

Script 中添加：
```typescript
import { useMessageStore } from '@/stores/messages'
const msgStore = useMessageStore()
const unreadTotal = computed(() => msgStore.unreadTotal)

// 定期拉取未读数（WebSocket 也会更新）
let unreadTimer: ReturnType<typeof setInterval> | null = null
onMounted(() => {
  if (auth.isLoggedIn) {
    unreadTimer = setInterval(() => msgStore.loadConversations(), 15000)
  }
})
onUnmounted(() => { if (unreadTimer) clearInterval(unreadTimer) })
```

Style：
```css
.msg-entry { position: relative; margin-right: var(--space-md); color: var(--body); }
.msg-entry:hover { color: var(--ink); }
.msg-badge { position: absolute; top: -6px; right: -10px; background: var(--coral); color: #fff; font-size: 10px; font-weight: 600; min-width: 16px; height: 16px; border-radius: 8px; display: flex; align-items: center; justify-content: center; padding: 0 4px; }
```

- [ ] **Commit**

```bash
git add frontend/src/components/TopBar.vue
git commit -m "feat: add messaging entry with unread badge to TopBar"
```

---

### Task 12: 端到端验证

- [ ] **Step 1: 编译后端**

```bash
cd E:/ccProjects/aliyun_project/main-app
mvn compile -q
```

预期：BUILD SUCCESS

- [ ] **Step 2: 编译前端**

```bash
cd E:/ccProjects/aliyun_project/frontend
npm run build
```

预期：BUILD SUCCESS

- [ ] **Step 3: 重启所有服务**

```bash
# 重启 nginx
docker compose restart nginx
# 重启后端 (Ctrl+C 后重新启动)
mvn spring-boot:run "-Dspring-boot.run.profiles=local"
# 前端热更新自动生效
```

- [ ] **Step 4: 手动测试**

1. 浏览器打开两个隐身窗口，分别登录两个不同账号（需要先注册两个用户）
2. 用户 A 访问 `http://localhost/messages`，找到用户 B 发起会话
3. 用户 B 应收到 WebSocket 推送，TopBar 显示未读角标
4. 用户 B 点击进入会话，消息已读，角标清零

- [ ] **Step 5: Commit tag**

```bash
git tag v1.1-messaging
```

---
