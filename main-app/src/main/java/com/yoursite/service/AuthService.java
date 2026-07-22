package com.yoursite.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yoursite.dto.LoginRequest;
import com.yoursite.dto.LoginResponse;
import com.yoursite.dto.RegisterRequest;
import com.yoursite.entity.User;
import com.yoursite.mapper.UserMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final EmailService emailService;

    public AuthService(UserMapper userMapper, PasswordEncoder passwordEncoder,
                       JwtService jwtService, EmailService emailService) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.emailService = emailService;
    }

    public void register(RegisterRequest req) {
        if (!emailService.verifyCode(req.getEmail(), req.getVerifyCode())) {
            throw new RuntimeException("验证码错误或已过期");
        }
        if (userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getEmail, req.getEmail())) > 0) {
            throw new RuntimeException("邮箱已被注册");
        }
        if (userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, req.getUsername())) > 0) {
            throw new RuntimeException("用户名已被占用");
        }
        User user = new User();
        user.setEmail(req.getEmail());
        user.setUsername(req.getUsername());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setStatus(1);
        userMapper.insert(user);
    }

    public LoginResponse login(LoginRequest req) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getEmail, req.getAccount())
                .or()
                .eq(User::getUsername, req.getAccount()));
        if (user == null || user.getStatus() != 1) {
            throw new RuntimeException("账号不存在或未激活");
        }
        if (!passwordEncoder.matches(req.getPassword(), user.getPassword())) {
            throw new RuntimeException("密码错误");
        }
        String accessToken = jwtService.generateAccessToken(user.getId(), user.getUsername(), user.getEmail());
        String refreshToken = jwtService.generateRefreshToken(user.getId());
        return new LoginResponse(accessToken, user.getId(), user.getUsername(), user.getAvatarUrl());
    }

    public String refreshAccessToken(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) throw new RuntimeException("用户不存在");
        return jwtService.generateAccessToken(user.getId(), user.getUsername());
    }

    public void logout(Long userId, String tokenId, long expirationTime) {
        jwtService.revokeRefreshToken(userId);
        jwtService.blacklistToken(tokenId, expirationTime);
    }
}
