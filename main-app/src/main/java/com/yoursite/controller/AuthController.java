package com.yoursite.controller;

import com.yoursite.dto.*;
import com.yoursite.service.AuthService;
import com.yoursite.service.EmailService;
import com.yoursite.service.JwtService;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final EmailService emailService;
    private final JwtService jwtService;

    public AuthController(AuthService authService, EmailService emailService,
                          JwtService jwtService) {
        this.authService = authService;
        this.emailService = emailService;
        this.jwtService = jwtService;
    }

    @PostMapping("/register")
    public ApiResponse<Void> register(@Valid @RequestBody RegisterRequest req) {
        authService.register(req);
        return ApiResponse.success(null);
    }

    @PostMapping("/send-code")
    public ApiResponse<Void> sendCode(@RequestParam String email) {
        emailService.sendVerifyCode(email);
        return ApiResponse.success(null);
    }

    @PostMapping("/verify-email")
    public ApiResponse<Void> verifyEmail(@RequestParam String email, @RequestParam String code) {
        if (!emailService.verifyCode(email, code)) {
            return ApiResponse.error(400, "验证码错误或已过期");
        }
        return ApiResponse.success(null);
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest req,
                                             HttpServletResponse response) {
        LoginResponse result = authService.login(req);
        return ApiResponse.success(result);
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(@AuthenticationPrincipal Long userId,
                                     @RequestHeader("Authorization") String authHeader) {
        String token = authHeader.substring(7);
        Claims claims = jwtService.parseToken(token);
        authService.logout(userId, claims.getId(),
                claims.getExpiration().getTime());
        return ApiResponse.success(null);
    }

    @PostMapping("/refresh")
    public ApiResponse<LoginResponse> refresh(@RequestHeader("Authorization") String authHeader) {
        Long userId;
        try {
            String token = authHeader.substring(7);
            Claims claims = jwtService.parseToken(token);
            userId = Long.valueOf(claims.getSubject());
        } catch (io.jsonwebtoken.ExpiredJwtException e) {
            userId = Long.valueOf(e.getClaims().getSubject());
        } catch (Exception e) {
            return ApiResponse.error(401, "token invalid");
        }
        String accessToken = authService.refreshAccessToken(userId);
        return ApiResponse.success(new LoginResponse(
                accessToken, userId, null, null));
    }

    @GetMapping("/sso/verify")
    public ApiResponse<Long> ssoVerify(@RequestHeader("Authorization") String authHeader) {
        try {
            String token = authHeader.substring(7);
            Claims claims = jwtService.parseToken(token);
            if (jwtService.isTokenBlacklisted(claims.getId())) {
                return ApiResponse.error(401, "token invalid");
            }
            return ApiResponse.success(Long.valueOf(claims.getSubject()));
        } catch (Exception e) {
            return ApiResponse.error(401, "token invalid");
        }
    }
}
