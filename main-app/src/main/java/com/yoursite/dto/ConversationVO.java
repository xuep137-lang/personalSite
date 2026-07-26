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
