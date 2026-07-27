package com.yoursite.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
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
        Long a = Math.min(fromUserId, req.getToUserId());
        Long b = Math.max(fromUserId, req.getToUserId());
        Conversation conv = convMapper.selectOne(new LambdaQueryWrapper<Conversation>()
                .eq(Conversation::getUser1Id, a).eq(Conversation::getUser2Id, b));
        if (conv == null) {
            conv = new Conversation();
            conv.setUser1Id(a); conv.setUser2Id(b);
            convMapper.insert(conv);
        }
        PrivateMessage msg = new PrivateMessage();
        msg.setConversationId(conv.getId()); msg.setFromUserId(fromUserId);
        msg.setToUserId(req.getToUserId()); msg.setContent(content);
        msgMapper.insert(msg);
        // Reload to get auto-generated fields (id, created_at)
        msg = msgMapper.selectById(msg.getId());
        conv.setLastMessage(content.length() > 100 ? content.substring(0, 100) : content);
        conv.setLastMessageAt(msg.getCreatedAt());
        convMapper.updateById(conv);
        redis.opsForHash().increment("unread:" + req.getToUserId(), conv.getId().toString(), 1L);
        String push = String.format("{\"type\":\"new_message\",\"conversationId\":%d,\"fromUserId\":%d,\"content\":\"%s\"}",
                conv.getId(), fromUserId, content.replace("\"", "\\\""));
        ChatWebSocketHandler.pushToUser(req.getToUserId(), push);
        User fromUser = userMapper.selectById(fromUserId);
        return MessageVO.builder().id(msg.getId()).fromUserId(fromUserId)
                .fromUsername(fromUser != null ? fromUser.getUsername() : "")
                .fromAvatarUrl(fromUser != null ? fromUser.getAvatarUrl() : "")
                .content(content).isRead(0).createdAt(msg.getCreatedAt()).isMine(true).build();
    }

    public void markRead(Long conversationId, Long userId) {
        LambdaUpdateWrapper<PrivateMessage> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(PrivateMessage::getConversationId, conversationId)
                .eq(PrivateMessage::getToUserId, userId)
                .eq(PrivateMessage::getIsRead, 0)
                .set(PrivateMessage::getIsRead, 1);
        msgMapper.update(null, updateWrapper);
        redis.opsForHash().put("unread:" + userId, conversationId.toString(), "0");
    }

    public int getUnreadCount(Long userId) {
        Map<Object, Object> map = redis.opsForHash().entries("unread:" + userId);
        return map.values().stream().mapToInt(v -> Integer.parseInt(v.toString())).sum();
    }
}
