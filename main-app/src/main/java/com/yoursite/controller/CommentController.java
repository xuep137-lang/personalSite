package com.yoursite.controller;

import com.yoursite.dto.ApiResponse;
import com.yoursite.dto.CommentRequest;
import com.yoursite.service.CommentService;
import com.yoursite.service.CommentService.CommentVO;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/posts")
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    @GetMapping("/{postId}/comments")
    public ApiResponse<List<CommentVO>> list(@PathVariable Long postId) {
        return ApiResponse.success(commentService.getCommentsByPost(postId));
    }

    @PostMapping("/{postId}/comments")
    public ApiResponse<CommentVO> create(@PathVariable Long postId,
                                          @Valid @RequestBody CommentRequest req,
                                          @AuthenticationPrincipal Long userId) {
        return ApiResponse.success(commentService.addComment(postId, userId, req));
    }
}

@RestController
@RequestMapping("/api/comments")
class CommentDeleteController {

    private final CommentService commentService;

    public CommentDeleteController(CommentService commentService) {
        this.commentService = commentService;
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id,
                                     @AuthenticationPrincipal Long userId) {
        commentService.deleteComment(id, userId);
        return ApiResponse.success(null);
    }
}
