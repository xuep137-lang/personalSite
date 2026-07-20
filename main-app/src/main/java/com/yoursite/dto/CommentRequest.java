package com.yoursite.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CommentRequest {
    private Long parentId;
    @NotBlank
    private String content;
}
