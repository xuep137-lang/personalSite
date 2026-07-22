package com.example.imageshare.dao;

import com.example.imageshare.config.DBUtil;
import com.example.imageshare.entity.Image;
import com.example.imageshare.entity.Tag;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class ImageDao {

    public List<Image> findAll() {
        String sql = "SELECT image_id, user_id, title, description, image_path, upload_time, view_count, download_count, width, height " +
                "FROM image ORDER BY upload_time DESC";
        return queryImages(sql, null, null);
    }

    public List<Image> findByUserId(Long userId) {
        String sql = "SELECT image_id, user_id, title, description, image_path, upload_time, view_count, download_count, status, review_reason " +
                "FROM image WHERE user_id = ? ORDER BY upload_time DESC";
        return queryImages(sql, userId, null);
    }

    public List<Image> findByImageIds(List<Long> imageIds, Long currentUserId) {
        if (imageIds == null || imageIds.isEmpty()) {
            return List.of();
        }
        String placeholders = imageIds.stream().map(v -> "?").collect(Collectors.joining(","));
        String sql = "SELECT image_id, user_id, title, description, image_path, upload_time, view_count, download_count, status, review_reason " +
                "FROM image WHERE image_id IN (" + placeholders + ") ORDER BY upload_time DESC";
        List<Image> images = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < imageIds.size(); i++) {
                ps.setLong(i + 1, imageIds.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    images.add(mapImage(conn, rs, currentUserId));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to query favorites", e);
        }
        return images;
    }

    public List<Image> findPage(int offset, int limit, String keyword, Long currentUserId) {
        StringBuilder sql = new StringBuilder("SELECT image_id, user_id, title, description, image_path, upload_time, view_count, download_count, width, height, status, review_reason FROM image ");
        if (keyword != null && !keyword.isBlank()) {
            sql.append("WHERE status = 'APPROVED' AND (title LIKE ? OR description LIKE ?) ");
        } else {
            sql.append("WHERE status = 'APPROVED' ");
        }
        sql.append("ORDER BY upload_time DESC LIMIT ? OFFSET ?");
        List<Image> images = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int idx = 1;
            if (keyword != null && !keyword.isBlank()) {
                String like = "%" + keyword.trim() + "%";
                ps.setString(idx++, like);
                ps.setString(idx++, like);
            }
            ps.setInt(idx++, limit);
            ps.setInt(idx, offset);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Image image = mapImage(conn, rs, currentUserId);
                    images.add(image);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to query image page", e);
        }
        return images;
    }

    public int countAll(String keyword) {
        String base = "SELECT COUNT(1) total FROM image WHERE status = 'APPROVED'";
        String sql = (keyword == null || keyword.isBlank())
                ? base
                : base + " AND (title LIKE ? OR description LIKE ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (keyword != null && !keyword.isBlank()) {
                String like = "%" + keyword.trim() + "%";
                ps.setString(1, like);
                ps.setString(2, like);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("total") : 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to count images", e);
        }
    }

    public long createImage(Long userId, String title, String description, String imagePath, Integer width, Integer height) {
        String sql = "INSERT INTO image(user_id, title, description, image_path, width, height) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, userId);
            ps.setString(2, title);
            ps.setString(3, description);
            ps.setString(4, imagePath);
            if (width != null) ps.setInt(5, width); else ps.setNull(5, Types.INTEGER);
            if (height != null) ps.setInt(6, height); else ps.setNull(6, Types.INTEGER);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getLong(1);
                }
            }
            throw new RuntimeException("Image id not returned after insert");
        } catch (SQLException e) {
            throw new RuntimeException("Failed to create image", e);
        }
    }

    public void addTagToImage(long imageId, long tagId) {
        String sql = "INSERT IGNORE INTO image_tag(image_id, tag_id) VALUES (?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, imageId);
            ps.setLong(2, tagId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to bind image and tag", e);
        }
    }

    public void incrementDownloadCount(Long imageId) {
        String sql = "UPDATE image SET download_count = download_count + 1 WHERE image_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, imageId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to increment download count", e);
        }
    }

    public List<Image> findRelatedByTags(Long excludeImageId, List<String> tagNames, Long currentUserId) {
        if (tagNames.isEmpty()) return List.of();
        StringBuilder sql = new StringBuilder(
            "SELECT DISTINCT i.image_id, i.user_id, i.title, i.description, i.image_path, i.upload_time, i.view_count, i.download_count, i.width, i.height " +
            "FROM image i JOIN image_tag it ON i.image_id = it.image_id JOIN tag t ON it.tag_id = t.tag_id " +
            "WHERE i.image_id != ? AND t.tag_name IN (");
        for (int i = 0; i < tagNames.size(); i++) {
            if (i > 0) sql.append(",");
            sql.append("?");
        }
        sql.append(") ORDER BY i.upload_time DESC LIMIT 12");
        List<Image> images = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            ps.setLong(1, excludeImageId);
            for (int i = 0; i < tagNames.size(); i++) {
                ps.setString(i + 2, tagNames.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    images.add(mapImage(conn, rs, currentUserId));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询相关图片失败", e);
        }
        return images;
    }

    public List<Image> findPending(int offset, int limit) {
        String sql = "SELECT image_id, user_id, title, description, image_path, upload_time, view_count, download_count, width, height, status, review_reason FROM image WHERE status = 'PENDING' ORDER BY upload_time ASC LIMIT ? OFFSET ?";
        List<Image> images = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            ps.setInt(2, offset);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    images.add(mapImage(conn, rs, null));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询待审核图片失败", e);
        }
        return images;
    }

    public int countPending() {
        String sql = "SELECT COUNT(1) total FROM image WHERE status = 'PENDING'";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt("total") : 0;
        } catch (SQLException e) {
            throw new RuntimeException("计数待审核图片失败", e);
        }
    }

    public void approveImage(Long imageId, Long reviewerId) {
        String sql = "UPDATE image SET status = 'APPROVED', reviewer_id = ?, review_time = NOW() WHERE image_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, reviewerId);
            ps.setLong(2, imageId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("审核通过失败", e);
        }
    }

    public void rejectImage(Long imageId, Long reviewerId, String reason) {
        String sql = "UPDATE image SET status = 'REJECTED', reviewer_id = ?, review_time = NOW(), review_reason = ? WHERE image_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, reviewerId);
            ps.setString(2, reason);
            ps.setLong(3, imageId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("审核拒绝失败", e);
        }
    }

    private List<Image> queryImages(String sql, Long userId, Long currentUserId) {
        List<Image> images = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (userId != null) {
                ps.setLong(1, userId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    images.add(mapImage(conn, rs, currentUserId));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to query images", e);
        }
        return images;
    }

    Image mapImage(Connection conn, ResultSet rs, Long currentUserId) throws SQLException {
        Image image = new Image();
        image.setId(rs.getLong("image_id"));
        image.setUserId(rs.getLong("user_id"));
        image.setTitle(rs.getString("title"));
        image.setDescription(rs.getString("description"));
        String imagePath = rs.getString("image_path");
        image.setImagePath(imagePath);
        image.setImageUrl(imagePath);
        image.setCreatedAt(rs.getTimestamp("upload_time"));
        image.setViewCount(rs.getLong("view_count"));
        image.setDownloadCount(rs.getLong("download_count"));
        try { image.setImageStatus(rs.getString("status")); } catch (SQLException ignored) {}
        try { image.setReviewReason(rs.getString("review_reason")); } catch (SQLException ignored) {}
        try { image.setWidth(rs.getInt("width")); if (rs.wasNull()) image.setWidth(null); } catch (SQLException ignored) {}
        try { image.setHeight(rs.getInt("height")); if (rs.wasNull()) image.setHeight(null); } catch (SQLException ignored) {}
        image.setFavoriteCount(countFavoritesByImageId(conn, image.getId()));
        image.setFavorited(currentUserId != null && hasFavorited(conn, currentUserId, image.getId()));
        image.setTags(findTagsByImageId(conn, image.getId()));
        return image;
    }

    private List<Tag> findTagsByImageId(Connection conn, Long imageId) throws SQLException {
        String sql = "SELECT t.tag_id, t.tag_name FROM tag t " +
                "INNER JOIN image_tag it ON t.tag_id = it.tag_id WHERE it.image_id = ?";
        List<Tag> tags = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, imageId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Tag tag = new Tag();
                    tag.setId(rs.getLong("tag_id"));
                    tag.setName(rs.getString("tag_name"));
                    tags.add(tag);
                }
            }
        }
        return tags;
    }

    private Long countFavoritesByImageId(Connection conn, Long imageId) throws SQLException {
        String sql = "SELECT COUNT(1) total FROM user_favorite_image WHERE image_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, imageId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong("total") : 0L;
            }
        }
    }

    private boolean hasFavorited(Connection conn, Long userId, Long imageId) throws SQLException {
        String sql = "SELECT 1 FROM user_favorite_image WHERE user_id = ? AND image_id = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setLong(2, imageId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }
}
