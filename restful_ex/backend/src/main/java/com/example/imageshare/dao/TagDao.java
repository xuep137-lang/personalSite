package com.example.imageshare.dao;

import com.example.imageshare.config.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class TagDao {

    public Long findTagIdByName(String tagName) {
        String sql = "SELECT tag_id FROM tag WHERE tag_name = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tagName);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong("tag_id") : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to query tag", e);
        }
    }

    public Long createTag(String tagName) {
        String sql = "INSERT INTO tag(tag_name) VALUES (?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, tagName);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getLong(1);
                }
            }
            throw new RuntimeException("Tag id not returned after insert");
        } catch (SQLException e) {
            throw new RuntimeException("Failed to create tag", e);
        }
    }
}
