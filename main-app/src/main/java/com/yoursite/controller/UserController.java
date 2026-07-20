package com.yoursite.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yoursite.dto.ApiResponse;
import com.yoursite.dto.BlogPostListResponse;
import com.yoursite.dto.UserProfileResponse;
import com.yoursite.entity.User;
import com.yoursite.entity.BlogPost;
import com.yoursite.mapper.BlogPostMapper;
import com.yoursite.mapper.UserMapper;
import com.yoursite.service.BlogPostService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserMapper userMapper;
    private final BlogPostMapper blogPostMapper;
    private final BlogPostService blogPostService;

    public UserController(UserMapper userMapper, BlogPostMapper blogPostMapper,
                          BlogPostService blogPostService) {
        this.userMapper = userMapper;
        this.blogPostMapper = blogPostMapper;
        this.blogPostService = blogPostService;
    }

    @GetMapping("/{id}")
    public ApiResponse<UserProfileResponse> profile(@PathVariable Long id) {
        User user = userMapper.selectById(id);
        if (user == null) return ApiResponse.error(404, "用户不存在");
        long postCount = blogPostMapper.selectCount(
                new LambdaQueryWrapper<BlogPost>()
                        .eq(BlogPost::getAuthorId, id)
                        .eq(BlogPost::getStatus, 1));
        return ApiResponse.success(UserProfileResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .avatarUrl(user.getAvatarUrl())
                .bio(user.getBio())
                .postCount(postCount)
                .createdAt(user.getCreatedAt())
                .build());
    }

    @GetMapping("/{id}/posts")
    public ApiResponse<IPage<BlogPostListResponse>> userPosts(
            @PathVariable Long id,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.success(blogPostService.listPostsByUser(page, size, id));
    }

    @PutMapping("/profile")
    public ApiResponse<Void> updateProfile(@RequestBody Map<String, String> body,
                                            @AuthenticationPrincipal Long userId) {
        User user = userMapper.selectById(userId);
        if (body.containsKey("bio")) user.setBio(body.get("bio"));
        if (body.containsKey("avatarUrl")) user.setAvatarUrl(body.get("avatarUrl"));
        userMapper.updateById(user);
        return ApiResponse.success(null);
    }
}
