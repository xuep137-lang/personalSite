package com.yoursite.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yoursite.dto.CommentRequest;
import com.yoursite.entity.Comment;
import com.yoursite.entity.User;
import com.yoursite.mapper.CommentMapper;
import com.yoursite.mapper.UserMapper;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class CommentService {

    private final CommentMapper commentMapper;
    private final UserMapper userMapper;

    public CommentService(CommentMapper commentMapper, UserMapper userMapper) {
        this.commentMapper = commentMapper;
        this.userMapper = userMapper;
    }

    public record CommentVO(Long id, Long postId, Long userId, String username,
                            String avatarUrl, Long parentId, String content,
                            Date createdAt, List<CommentVO> replies) {}

    public List<CommentVO> getCommentsByPost(Long postId) {
        List<Comment> all = commentMapper.selectList(
                new LambdaQueryWrapper<Comment>()
                        .eq(Comment::getPostId, postId)
                        .orderByAsc(Comment::getCreatedAt));

        Set<Long> userIds = all.stream().map(Comment::getUserId).collect(Collectors.toSet());
        Map<Long, User> userMap = userIds.isEmpty() ? new HashMap<>()
                : userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        Map<Long, CommentVO> voMap = new LinkedHashMap<>();
        List<CommentVO> roots = new ArrayList<>();

        for (Comment c : all) {
            User u = userMap.get(c.getUserId());
            CommentVO vo = new CommentVO(c.getId(), c.getPostId(), c.getUserId(),
                    u != null ? u.getUsername() : "", u != null ? u.getAvatarUrl() : "",
                    c.getParentId(), c.getContent(),
                    Date.from(c.getCreatedAt().atZone(java.time.ZoneId.systemDefault()).toInstant()),
                    new ArrayList<>());
            voMap.put(c.getId(), vo);
            if (c.getParentId() == null) {
                roots.add(vo);
            } else {
                CommentVO parent = voMap.get(c.getParentId());
                if (parent != null) {
                    parent.replies().add(vo);
                }
            }
        }
        return roots;
    }

    public CommentVO addComment(Long postId, Long userId, CommentRequest req) {
        Comment c = new Comment();
        c.setPostId(postId);
        c.setUserId(userId);
        c.setParentId(req.getParentId());
        c.setContent(req.getContent());
        commentMapper.insert(c);
        User u = userMapper.selectById(userId);
        return new CommentVO(c.getId(), c.getPostId(), c.getUserId(),
                u.getUsername(), u.getAvatarUrl(), c.getParentId(),
                c.getContent(), new Date(), new ArrayList<>());
    }

    public void deleteComment(Long commentId, Long userId) {
        Comment c = commentMapper.selectById(commentId);
        if (c == null || !c.getUserId().equals(userId)) {
            throw new RuntimeException("无权限删除");
        }
        commentMapper.deleteById(commentId);
    }
}
