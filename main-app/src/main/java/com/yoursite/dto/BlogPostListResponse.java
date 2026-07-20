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
