package com.yoursite.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class BlogPostRequest {
    @NotBlank @Size(min = 1, max = 255)
    private String title;
    private String content;
    @Size(max = 500)
    private String summary;
    private String coverUrl;
    private Integer status;
}
