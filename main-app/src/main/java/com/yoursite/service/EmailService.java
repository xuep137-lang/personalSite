package com.yoursite.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.Random;
import java.util.concurrent.TimeUnit;

@Service
public class EmailService {

    private final JavaMailSender mailSender;
    private final StringRedisTemplate redisTemplate;
    private final Random random = new Random();

    @Value("${spring.mail.username}")
    private String from;

    public EmailService(JavaMailSender mailSender, StringRedisTemplate redisTemplate) {
        this.mailSender = mailSender;
        this.redisTemplate = redisTemplate;
    }

    public void sendVerifyCode(String toEmail) {
        String code = String.format("%06d", random.nextInt(1000000));
        redisTemplate.opsForValue().set("verify_code:" + toEmail, code, 5, TimeUnit.MINUTES);

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(toEmail);
        message.setSubject("邮箱验证码 - 个人博客");
        message.setText("您的验证码是：" + code + "，有效期 5 分钟。");
        mailSender.send(message);
    }

    public boolean verifyCode(String email, String code) {
        String stored = redisTemplate.opsForValue().get("verify_code:" + email);
        return code.equals(stored);
    }
}
