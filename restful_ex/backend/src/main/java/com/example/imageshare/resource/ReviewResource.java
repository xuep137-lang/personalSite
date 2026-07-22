package com.example.imageshare.resource;

import com.example.imageshare.dao.ImageDao;
import com.example.imageshare.dao.UserDao;
import com.example.imageshare.dto.ReviewRequest;
import com.example.imageshare.entity.Image;
import com.example.imageshare.entity.User;
import com.example.imageshare.exception.BusinessException;
import com.example.imageshare.filter.JwtAuthFilter;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
@Path("/review")
public class ReviewResource {

    private final ImageDao imageDao = new ImageDao();
    private final UserDao userDao = new UserDao();

    @GET
    @Path("/pending")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getPending(@QueryParam("page") Integer page, @QueryParam("pageSize") Integer pageSize) {
        Long userId = JwtAuthFilter.getCurrentUserId();
        User user = userId != null ? userDao.findById(userId) : null;
        if (user == null || !"REVIEWER".equals(user.getRole())) {
            throw new BusinessException(403, "无审核权限");
        }
        int p = page == null ? 1 : page;
        int ps = pageSize == null ? 20 : pageSize;
        int offset = (p - 1) * ps;
        List<Image> records = imageDao.findPending(offset, ps);
        int total = imageDao.countPending();
        return Response.ok(Map.of("page", p, "pageSize", ps, "total", total, "records", records)).build();
    }

    @POST
    @Path("/{imageId}/approve")
    @Produces(MediaType.APPLICATION_JSON)
    public Response approve(@PathParam("imageId") Long imageId) {
        Long userId = JwtAuthFilter.getCurrentUserId();
        User user = userId != null ? userDao.findById(userId) : null;
        if (user == null || !"REVIEWER".equals(user.getRole())) {
            throw new BusinessException(403, "无审核权限");
        }
        imageDao.approveImage(imageId, userId);
        return Response.ok("{\"message\":\"已通过审核\"}").build();
    }

    @POST
    @Path("/{imageId}/reject")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response reject(@PathParam("imageId") Long imageId, ReviewRequest request) {
        Long userId = JwtAuthFilter.getCurrentUserId();
        User user = userId != null ? userDao.findById(userId) : null;
        if (user == null || !"REVIEWER".equals(user.getRole())) {
            throw new BusinessException(403, "无审核权限");
        }
        if (request.getReason() == null || request.getReason().isBlank()) {
            throw new BusinessException(400, "拒绝理由不能为空");
        }
        imageDao.rejectImage(imageId, userId, request.getReason());
        return Response.ok("{\"message\":\"已拒绝\"}").build();
    }
}
