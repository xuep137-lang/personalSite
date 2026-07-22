package com.example.imageshare.service;

import com.example.imageshare.dao.UserDao;
import com.example.imageshare.dto.LoginRequest;
import com.example.imageshare.dto.RegisterRequest;
import com.example.imageshare.entity.User;
import com.example.imageshare.exception.BusinessException;
import com.example.imageshare.util.JwtUtil;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class UserService {

    private final UserDao userDao = new UserDao();
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public Map<String, Object> register(RegisterRequest request) {
        if (request.getUsername() == null || request.getUsername().isBlank() ||
                request.getPassword() == null || request.getPassword().isBlank()) {
            throw new BusinessException(400, "用户名和密码不能为空");
        }
        if (userDao.findByUsername(request.getUsername()) != null) {
            throw new BusinessException(409, "用户名已存在");
        }
        String role = (request.getRole() != null && "REVIEWER".equals(request.getRole())) ? "REVIEWER" : "USER";
        if ("REVIEWER".equals(role)) {
            if (request.getInviteCode() == null || request.getInviteCode().isBlank()) {
                throw new BusinessException(400, "审核员注册需要邀请码");
            }
        }
        User user = new User();
        user.setUsername(request.getUsername().trim());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setNickname(request.getNickname());
        user.setEmail(request.getEmail());
        user.setAvatarUrl(request.getAvatarUrl());
        user.setRole(role);
        long userId = userDao.createUser(user);
        if ("REVIEWER".equals(role)) {
            boolean used = userDao.useInviteCode(request.getInviteCode().trim(), userId);
            if (!used) {
                throw new BusinessException(400, "邀请码无效或已被使用");
            }
        }
        User created = userDao.findById(userId);
        String token = JwtUtil.generateToken(created.getUserId(), created.getUsername(), created.getRole());
        created.setPassword(null);
        return Map.of("token", token, "user", created);
    }

    public Map<String, Object> ssoLogin(Long mainSiteUserId, String username, String email) {
        User user = userDao.findByMainSiteUserId(mainSiteUserId);
        if (user == null) {
            user = new User();
            user.setUsername(username != null ? username : "user_" + mainSiteUserId);
            user.setEmail(email != null ? email : "");
            user.setPassword("");
            user.setRole("USER");
            user.setMainSiteUserId(mainSiteUserId);
            long localId = userDao.createUser(user);
            user.setUserId(localId);
        }
        String token = JwtUtil.generateToken(user.getUserId(), user.getUsername(), user.getRole());
        user.setPassword(null);
        return Map.of("token", token, "user", user);
    }

    public Map<String, Object> login(LoginRequest request) {
        if (request.getUsername() == null || request.getUsername().isBlank() ||
                request.getPassword() == null || request.getPassword().isBlank()) {
            throw new BusinessException(400, "用户名和密码不能为空");
        }
        User user = userDao.findByUsername(request.getUsername());
        if (user == null) {
            throw new BusinessException(404, "账号不存在");
        }
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(401, "密码错误");
        }
        String token = JwtUtil.generateToken(user.getUserId(), user.getUsername(), user.getRole());
        user.setPassword(null);
        return Map.of("token", token, "user", user);
    }

    public User findById(Long userId) {
        return userDao.findById(userId);
    }

    public void addFavoriteImage(Long userId, Long imageId) {
        userDao.addFavoriteImage(userId, imageId);
    }

    public void removeFavoriteImage(Long userId, Long imageId) {
        userDao.removeFavoriteImage(userId, imageId);
    }

    public boolean hasFavorite(Long userId, Long imageId) {
        return userDao.hasFavorite(userId, imageId);
    }

    public java.util.List<Long> listFavoriteImageIds(Long userId) {
        return userDao.findFavoriteImageIds(userId);
    }
}
