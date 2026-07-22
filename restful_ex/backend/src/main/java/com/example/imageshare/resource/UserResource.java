package com.example.imageshare.resource;

import com.example.imageshare.dto.LoginRequest;
import com.example.imageshare.dto.RegisterRequest;
import com.example.imageshare.entity.User;
import com.example.imageshare.filter.JwtAuthFilter;
import com.example.imageshare.service.ImageService;
import com.example.imageshare.service.UserService;
import com.example.imageshare.util.JwtUtil;
import io.jsonwebtoken.Claims;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.springframework.stereotype.Component;

@Component
@Path("/users")
public class UserResource {

    private final UserService userService;
    private final ImageService imageService;

    public UserResource(UserService userService, ImageService imageService) {
        this.userService = userService;
        this.imageService = imageService;
    }

    @POST
    @Path("/login")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response login(LoginRequest request) {
        return Response.ok(userService.login(request)).build();
    }

    @POST
    @Path("/sso-login")
    @Produces(MediaType.APPLICATION_JSON)
    public Response ssoLogin(@HeaderParam("Authorization") String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return Response.status(401).entity("{\"message\":\"未登录\"}").build();
        }
        Claims claims = JwtUtil.parseToken(authHeader.substring(7));
        Long mainSiteUserId = JwtUtil.getUserId(claims);
        String username = JwtUtil.getUsername(claims);
        String email = JwtUtil.getEmail(claims);
        return Response.ok(userService.ssoLogin(mainSiteUserId, username, email)).build();
    }

    @POST
    @Path("/{userId}/favorites/{imageId}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response addFavorite(@PathParam("userId") Long userId, @PathParam("imageId") Long imageId) {
        userService.addFavoriteImage(userId, imageId);
        return Response.ok("{\"message\":\"favorite added\"}").build();
    }

    @DELETE
    @Path("/{userId}/favorites/{imageId}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response removeFavorite(@PathParam("userId") Long userId, @PathParam("imageId") Long imageId) {
        userService.removeFavoriteImage(userId, imageId);
        return Response.ok("{\"message\":\"favorite removed\"}").build();
    }

    @GET
    @Path("/{userId}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getProfile(@PathParam("userId") Long userId) {
        User user = userService.findById(userId);
        if (user == null) {
            return Response.status(Response.Status.NOT_FOUND).entity("{\"message\":\"user not found\"}").build();
        }
        user.setPassword(null);
        return Response.ok(user).build();
    }

    @GET
    @Path("/{userId}/images")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getMyImages(@PathParam("userId") Long userId) {
        return Response.ok(imageService.listImagesByUserId(userId)).build();
    }

    @GET
    @Path("/{userId}/favorites")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getFavoriteImages(@PathParam("userId") Long userId) {
        return Response.ok(imageService.listImagesByIds(userService.listFavoriteImageIds(userId), userId)).build();
    }
}
