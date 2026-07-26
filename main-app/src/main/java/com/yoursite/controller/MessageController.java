package com.yoursite.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yoursite.dto.*;
import com.yoursite.service.MessageService;
import jakarta.validation.Valid;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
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
        String rateKey = "rate:msg:" + userId;
        Long count = redis.opsForValue().increment(rateKey);
        if (count == 1) redis.expire(rateKey, Duration.ofSeconds(1));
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
