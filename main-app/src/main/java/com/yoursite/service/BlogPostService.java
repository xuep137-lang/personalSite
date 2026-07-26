package com.yoursite.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yoursite.dto.BlogPostListResponse;
import com.yoursite.dto.BlogPostRequest;
import com.yoursite.entity.BlogPost;
import com.yoursite.entity.User;
import com.yoursite.mapper.BlogPostMapper;
import com.yoursite.mapper.CommentMapper;
import com.yoursite.mapper.UserMapper;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class BlogPostService {

    private final BlogPostMapper blogPostMapper;
    private final UserMapper userMapper;
    private final CommentMapper commentMapper;
    private final StringRedisTemplate redisTemplate;

    public BlogPostService(BlogPostMapper blogPostMapper, UserMapper userMapper,
                           CommentMapper commentMapper, StringRedisTemplate redisTemplate) {
        this.blogPostMapper = blogPostMapper;
        this.userMapper = userMapper;
        this.commentMapper = commentMapper;
        this.redisTemplate = redisTemplate;
    }

    public BlogPostListResponse toListResponse(BlogPost post) {
        User author = userMapper.selectById(post.getAuthorId());
        long commentCount = commentMapper.selectCount(
                new LambdaQueryWrapper<com.yoursite.entity.Comment>()
                        .eq(com.yoursite.entity.Comment::getPostId, post.getId()));

        long views = post.getViewCount();
        String cached = redisTemplate.opsForValue().get("post:view:" + post.getId());
        if (cached != null) {
            views += Long.parseLong(cached);
        }

        return BlogPostListResponse.builder()
                .id(post.getId())
                .title(post.getTitle())
                .summary(post.getSummary())
                .coverUrl(post.getCoverUrl())
                .authorName(author != null ? author.getUsername() : "")
                .authorId(post.getAuthorId())
                .authorAvatar(author != null ? author.getAvatarUrl() : "")
                .viewCount(views)
                .commentCount((int) commentCount)
                .createdAt(post.getCreatedAt())
                .build();
    }

    public IPage<BlogPostListResponse> listPosts(int page, int size) {
        Page<BlogPost> pageReq = new Page<>(page, size);
        IPage<BlogPost> result = blogPostMapper.selectPage(pageReq,
                new LambdaQueryWrapper<BlogPost>()
                        .eq(BlogPost::getStatus, 1)
                        .orderByDesc(BlogPost::getCreatedAt));
        return result.convert(this::toListResponse);
    }

    public IPage<BlogPostListResponse> listPostsByUser(int page, int size, Long userId) {
        Page<BlogPost> pageReq = new Page<>(page, size);
        IPage<BlogPost> result = blogPostMapper.selectPage(pageReq,
                new LambdaQueryWrapper<BlogPost>()
                        .eq(BlogPost::getAuthorId, userId)
                        .eq(BlogPost::getStatus, 1)
                        .orderByDesc(BlogPost::getCreatedAt));
        return result.convert(this::toListResponse);
    }

    public BlogPost getPost(Long id) {
        BlogPost post = blogPostMapper.selectById(id);
        if (post != null) {
            redisTemplate.opsForValue().increment("post:view:" + id);
        }
        return post;
    }

    public BlogPost createPost(BlogPostRequest req, Long authorId) {
        BlogPost post = new BlogPost();
        post.setAuthorId(authorId);
        post.setTitle(req.getTitle());
        post.setContent(req.getContent());
        post.setSummary(req.getSummary() != null ? req.getSummary() : "");
        post.setCoverUrl(req.getCoverUrl() != null ? req.getCoverUrl() : "");
        post.setStatus(req.getStatus() != null ? req.getStatus() : 1);
        blogPostMapper.insert(post);
        return post;
    }

    public void updatePost(Long id, BlogPostRequest req, Long userId) {
        BlogPost post = blogPostMapper.selectById(id);
        if (post == null || !post.getAuthorId().equals(userId)) {
            throw new RuntimeException("无权限修改");
        }
        post.setTitle(req.getTitle());
        post.setContent(req.getContent());
        if (req.getSummary() != null) post.setSummary(req.getSummary());
        if (req.getCoverUrl() != null) post.setCoverUrl(req.getCoverUrl());
        if (req.getStatus() != null) post.setStatus(req.getStatus());
        blogPostMapper.updateById(post);
    }

    public void deletePost(Long id, Long userId) {
        BlogPost post = blogPostMapper.selectById(id);
        if (post == null || !post.getAuthorId().equals(userId)) {
            throw new RuntimeException("无权限删除");
        }
        blogPostMapper.deleteById(id);
    }
}
