package com.yoursite.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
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
    @JsonProperty("isMine")
    private boolean isMine;
}
