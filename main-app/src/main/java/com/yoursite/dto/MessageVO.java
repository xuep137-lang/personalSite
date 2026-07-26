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
