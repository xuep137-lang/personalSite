package com.example.imageshare.filter;

import com.example.imageshare.dao.UserDao;
import com.example.imageshare.entity.User;
import com.example.imageshare.util.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.PreMatching;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;

@Provider
@PreMatching
@Priority(Priorities.AUTHENTICATION - 100)
public class JwtAuthFilter implements ContainerRequestFilter {

    private static final ThreadLocal<Long> currentUserId = new ThreadLocal<>();
    private final UserDao userDao = new UserDao();

    public static Long getCurrentUserId() {
        return currentUserId.get();
    }

    @Override
    public void filter(ContainerRequestContext req) {
        String method = req.getMethod();
        String path = req.getUriInfo().getPath();

        boolean isPublic =
            path.startsWith("users/sso-login") ||
            (path.startsWith("images") && "GET".equalsIgnoreCase(method)) ||
            path.contains("/file/") ||
            path.startsWith("images/file/");

        String auth = req.getHeaderString("Authorization");

        if (isPublic) {
            if (auth != null && auth.startsWith("Bearer ")) {
                try {
                    Claims claims = JwtUtil.parseToken(auth.substring(7));
                    Long userId = resolveUserId(claims);
                    currentUserId.set(userId);
                } catch (JwtException e) {
                    currentUserId.set(null);
                }
            } else {
                currentUserId.set(null);
            }
            return;
        }

        if (auth == null || !auth.startsWith("Bearer ")) {
            req.abortWith(Response.status(401)
                    .entity("{\"status\":401,\"message\":\"未登录，请先登录\"}")
                    .type("application/json").build());
            return;
        }

        try {
            Claims claims = JwtUtil.parseToken(auth.substring(7));
            Long userId = resolveUserId(claims);
            if (userId == null) {
                req.abortWith(Response.status(401)
                        .entity("{\"status\":401,\"message\":\"用户不存在\"}")
                        .type("application/json").build());
                return;
            }
            currentUserId.set(userId);
        } catch (JwtException e) {
            req.abortWith(Response.status(401)
                    .entity("{\"status\":401,\"message\":\"登录已过期，请重新登录\"}")
                    .type("application/json").build());
        }
    }

    private Long resolveUserId(Claims claims) {
        Long mainSiteUserId = JwtUtil.getUserId(claims);
        String username = JwtUtil.getUsername(claims);
        String email = JwtUtil.getEmail(claims);

        User user = userDao.findByMainSiteUserId(mainSiteUserId);
        if (user != null) {
            return user.getUserId();
        }

        user = new User();
        user.setUsername(username != null ? username : "user_" + mainSiteUserId);
        user.setEmail(email != null ? email : "");
        user.setPassword("");
        user.setRole("USER");
        user.setMainSiteUserId(mainSiteUserId);
        long localId = userDao.createUser(user);
        return localId;
    }
}
