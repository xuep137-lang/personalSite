package com.example.imageshare.dao;

import com.example.imageshare.config.DBUtil;
import com.example.imageshare.entity.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class UserDao {

    public User findByUsername(String username) {
        String sql = "SELECT user_id, username, password, nickname, email, avatar_url, role, main_site_user_id, create_time FROM user WHERE username = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    User user = mapUser(rs);
                    user.setFavoriteImageIds(findFavoriteImageIds(conn, user.getUserId()));
                    return user;
                }
            }
            return null;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to query user", e);
        }
    }

    public User findByMainSiteUserId(Long mainSiteUserId) {
        String sql = "SELECT user_id, username, password, nickname, email, avatar_url, role, main_site_user_id, create_time FROM user WHERE main_site_user_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, mainSiteUserId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    User user = mapUser(rs);
                    user.setFavoriteImageIds(findFavoriteImageIds(conn, user.getUserId()));
                    return user;
                }
            }
            return null;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to query user by main site id", e);
        }
    }

    public User findById(Long userId) {
        String sql = "SELECT user_id, username, password, nickname, email, avatar_url, role, main_site_user_id, create_time FROM user WHERE user_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    User user = mapUser(rs);
                    user.setFavoriteImageIds(findFavoriteImageIds(conn, userId));
                    return user;
                }
            }
            return null;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to query user by id", e);
        }
    }

    public long createUser(User user) {
        String sql = "INSERT INTO user(username, password, nickname, email, avatar_url, role, main_site_user_id) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getPassword());
            ps.setString(3, user.getNickname());
            ps.setString(4, user.getEmail());
            ps.setString(5, user.getAvatarUrl());
            ps.setString(6, user.getRole() != null ? user.getRole() : "USER");
            ps.setObject(7, user.getMainSiteUserId());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getLong(1);
                }
            }
            throw new RuntimeException("User id not returned after insert");
        } catch (SQLException e) {
            throw new RuntimeException("Failed to create user", e);
        }
    }

    public void addFavoriteImage(Long userId, Long imageId) {
        String sql = "INSERT IGNORE INTO user_favorite_image(user_id, image_id) VALUES (?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setLong(2, imageId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to add favorite image", e);
        }
    }

    public void removeFavoriteImage(Long userId, Long imageId) {
        String sql = "DELETE FROM user_favorite_image WHERE user_id = ? AND image_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setLong(2, imageId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to remove favorite image", e);
        }
    }

    public boolean hasFavorite(Long userId, Long imageId) {
        String sql = "SELECT 1 FROM user_favorite_image WHERE user_id = ? AND image_id = ? LIMIT 1";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setLong(2, imageId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to query favorite", e);
        }
    }

    public List<Long> findFavoriteImageIds(Connection conn, Long userId) throws SQLException {
        String sql = "SELECT image_id FROM user_favorite_image WHERE user_id = ?";
        List<Long> imageIds = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    imageIds.add(rs.getLong("image_id"));
                }
            }
        }
        return imageIds;
    }

    public List<Long> findFavoriteImageIds(Long userId) {
        try (Connection conn = DBUtil.getConnection()) {
            return findFavoriteImageIds(conn, userId);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to query favorite image ids", e);
        }
    }

    public boolean useInviteCode(String code, Long userId) {
        String sql = "UPDATE reviewer_invite SET used_by = ? WHERE code = ? AND used_by IS NULL";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setString(2, code);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to use invite code", e);
        }
    }

    private User mapUser(ResultSet rs) throws SQLException {
        User user = new User();
        user.setUserId(rs.getLong("user_id"));
        user.setUsername(rs.getString("username"));
        user.setPassword(rs.getString("password"));
        user.setNickname(rs.getString("nickname"));
        user.setEmail(rs.getString("email"));
        user.setAvatarUrl(rs.getString("avatar_url"));
        user.setRole(rs.getString("role"));
        long mainSiteId = rs.getLong("main_site_user_id");
        if (!rs.wasNull()) user.setMainSiteUserId(mainSiteId);
        user.setCreateTime(rs.getTimestamp("create_time"));
        return user;
    }
}
