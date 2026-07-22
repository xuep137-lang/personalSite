package com.example.imageshare.dao;

import com.example.imageshare.config.DBUtil;
import com.example.imageshare.entity.Comment;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CommentDao {

    public List<Comment> findByImageId(Long imageId) {
        String sql = "SELECT c.comment_id, c.image_id, c.user_id, c.parent_id, c.content, c.create_time, " +
                "u.username, u.nickname, u.avatar_url " +
                "FROM comment c JOIN user u ON c.user_id = u.user_id " +
                "WHERE c.image_id = ? ORDER BY c.create_time ASC";
        List<Comment> comments = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, imageId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    comments.add(mapComment(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询评论失败", e);
        }
        return buildTree(comments);
    }

    public long create(Comment comment) {
        String sql = "INSERT INTO comment(image_id, user_id, parent_id, content) VALUES (?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, comment.getImageId());
            ps.setLong(2, comment.getUserId());
            if (comment.getParentId() != null) {
                ps.setLong(3, comment.getParentId());
            } else {
                ps.setNull(3, Types.BIGINT);
            }
            ps.setString(4, comment.getContent());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getLong(1);
            }
            throw new RuntimeException("评论ID未返回");
        } catch (SQLException e) {
            throw new RuntimeException("创建评论失败", e);
        }
    }

    public void deleteById(Long commentId, Long userId) {
        String sql = "DELETE FROM comment WHERE comment_id = ? AND user_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, commentId);
            ps.setLong(2, userId);
            int rows = ps.executeUpdate();
            if (rows == 0) throw new RuntimeException("评论不存在或无权删除");
        } catch (SQLException e) {
            throw new RuntimeException("删除评论失败", e);
        }
    }

    private Comment mapComment(ResultSet rs) throws SQLException {
        Comment c = new Comment();
        c.setCommentId(rs.getLong("comment_id"));
        c.setImageId(rs.getLong("image_id"));
        c.setUserId(rs.getLong("user_id"));
        c.setParentId(rs.getLong("parent_id"));
        if (rs.wasNull()) c.setParentId(null);
        c.setContent(rs.getString("content"));
        c.setCreateTime(rs.getTimestamp("create_time"));
        c.setUsername(rs.getString("username"));
        c.setNickname(rs.getString("nickname"));
        c.setAvatarUrl(rs.getString("avatar_url"));
        return c;
    }

    private List<Comment> buildTree(List<Comment> flat) {
        List<Comment> roots = new ArrayList<>();
        for (Comment c : flat) {
            if (c.getParentId() == null) {
                roots.add(c);
            } else {
                for (Comment parent : flat) {
                    if (parent.getCommentId().equals(c.getParentId())) {
                        parent.getReplies().add(c);
                        break;
                    }
                }
            }
        }
        return roots;
    }
}
