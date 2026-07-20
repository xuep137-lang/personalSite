package com.yoursite.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yoursite.dto.ApiResponse;
import com.yoursite.dto.BlogPostListResponse;
import com.yoursite.dto.BlogPostRequest;
import com.yoursite.entity.BlogPost;
import com.yoursite.service.BlogPostService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/posts")
public class BlogPostController {

    private final BlogPostService blogPostService;

    public BlogPostController(BlogPostService blogPostService) {
        this.blogPostService = blogPostService;
    }

    @GetMapping
    public ApiResponse<IPage<BlogPostListResponse>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.success(blogPostService.listPosts(page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<BlogPost> detail(@PathVariable Long id) {
        BlogPost post = blogPostService.getPost(id);
        if (post == null) return ApiResponse.error(404, "文章不存在");
        return ApiResponse.success(post);
    }

    @PostMapping
    public ApiResponse<Map<String, Long>> create(@Valid @RequestBody BlogPostRequest req,
                                                  @AuthenticationPrincipal Long userId) {
        BlogPost post = blogPostService.createPost(req, userId);
        return ApiResponse.success(Map.of("id", post.getId()));
    }

    @PutMapping("/{id}")
    public ApiResponse<Void> update(@PathVariable Long id,
                                     @Valid @RequestBody BlogPostRequest req,
                                     @AuthenticationPrincipal Long userId) {
        blogPostService.updatePost(id, req, userId);
        return ApiResponse.success(null);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id,
                                     @AuthenticationPrincipal Long userId) {
        blogPostService.deletePost(id, userId);
        return ApiResponse.success(null);
    }
}
