package com.example.imageshare.entity;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class User {
    private Long userId;
    private String username;
    private String password;
    private String nickname;
    private String email;
    private String avatarUrl;
    private String role;
    private Long mainSiteUserId;
    private Timestamp createTime;
    private List<Long> favoriteImageIds = new ArrayList<>();

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }

    public Timestamp getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Timestamp createTime) {
        this.createTime = createTime;
    }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public Long getMainSiteUserId() { return mainSiteUserId; }
    public void setMainSiteUserId(Long mainSiteUserId) { this.mainSiteUserId = mainSiteUserId; }

    public List<Long> getFavoriteImageIds() {
        return favoriteImageIds;
    }

    public void setFavoriteImageIds(List<Long> favoriteImageIds) {
        this.favoriteImageIds = favoriteImageIds;
    }
}
