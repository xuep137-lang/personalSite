package com.example.imageshare.resource;

import com.example.imageshare.dao.CommentDao;
import com.example.imageshare.dto.CommentRequest;
import com.example.imageshare.dto.CreateImageRequest;
import com.example.imageshare.entity.Comment;
import com.example.imageshare.entity.Image;
import com.example.imageshare.exception.BusinessException;
import com.example.imageshare.service.ImageService;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.StreamingOutput;
import org.glassfish.jersey.media.multipart.FormDataContentDisposition;
import org.glassfish.jersey.media.multipart.FormDataParam;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import com.example.imageshare.filter.JwtAuthFilter;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import com.example.imageshare.service.VisionService;

@Component
@Path("/images")
public class ImageResource {

    private final ImageService imageService;
    private final String uploadDir;
    private final VisionService visionService = new VisionService();
    private final CommentDao commentDao = new CommentDao();

    public ImageResource(ImageService imageService, @Value("${app.upload-dir:uploads}") String uploadDir) {
        this.imageService = imageService;
        this.uploadDir = uploadDir;
    }

    // ---- TEMP: migrate image dimensions ----
    @POST
    @Path("/migrate-dimensions")
    @Produces(MediaType.APPLICATION_JSON)
    public Response migrateDimensions() {
        com.example.imageshare.util.ImageDimensionUpdater.run(uploadDir);
        return Response.ok("{\"message\":\"done\"}").build();
    }

    // ---- comments ----

    @GET
    @Path("/{imageId}/comments")
    @Produces(MediaType.APPLICATION_JSON)
    public List<Comment> getComments(@PathParam("imageId") Long imageId) {
        return commentDao.findByImageId(imageId);
    }

    @POST
    @Path("/{imageId}/comment")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response postComment(@PathParam("imageId") Long imageId, CommentRequest request) {
        Long currentUserId = JwtAuthFilter.getCurrentUserId();
        if (currentUserId == null) throw new BusinessException(401, "请先登录");
        if (request.getContent() == null || request.getContent().isBlank()) {
            throw new BusinessException(400, "评论内容不能为空");
        }
        Comment comment = new Comment();
        comment.setImageId(imageId);
        comment.setUserId(currentUserId);
        comment.setParentId(request.getParentId());
        comment.setContent(request.getContent().trim());
        long id = commentDao.create(comment);
        return Response.ok("{\"commentId\":" + id + "}").build();
    }

    @DELETE
    @Path("/comment/{commentId}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response deleteComment(@PathParam("commentId") Long commentId) {
        Long currentUserId = JwtAuthFilter.getCurrentUserId();
        if (currentUserId == null) throw new BusinessException(401, "请先登录");
        commentDao.deleteById(commentId, currentUserId);
        return Response.ok("{\"message\":\"评论已删除\"}").build();
    }

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public List<Image> listImages() {
        return imageService.listImages();
    }

    @GET
    @Path("/page")
    @Produces(MediaType.APPLICATION_JSON)
    public Response listImagePage(
            @QueryParam("page") Integer page,
            @QueryParam("pageSize") Integer pageSize,
            @QueryParam("keyword") String keyword,
            @QueryParam("userId") Long userId
    ) {
        int safePage = page == null ? 1 : page;
        int safePageSize = pageSize == null ? 20 : pageSize;
        List<Image> records = imageService.listImagePage(safePage, safePageSize, keyword, userId);
        int total = imageService.countImages(keyword);
        return Response.ok(Map.of(
                "page", safePage,
                "pageSize", safePageSize,
                "total", total,
                "records", records
        )).build();
    }

    @GET
    @Path("/user/{userId}")
    @Produces(MediaType.APPLICATION_JSON)
    public List<Image> listImagesByUser(@PathParam("userId") Long userId) {
        return imageService.listImagesByUserId(userId);
    }

    @POST
    @Path("/user/{userId}")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response createImage(@PathParam("userId") Long userId, CreateImageRequest request) {
        long imageId = imageService.createImage(userId, request);
        return Response.ok("{\"imageId\":" + imageId + "}").build();
    }

    @POST
    @Path("/user/{userId}/upload")
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    @Produces(MediaType.APPLICATION_JSON)
    public Response uploadImage(
            @PathParam("userId") Long userId,
            @FormDataParam("file") InputStream fileInputStream,
            @FormDataParam("file") FormDataContentDisposition fileDetail,
            @FormDataParam("title") String title,
            @FormDataParam("description") String description,
            @FormDataParam("tags") String tags
    ) {
        if (fileInputStream == null || fileDetail == null) {
            return Response.status(Response.Status.BAD_REQUEST).entity("{\"message\":\"file is required\"}").build();
        }
        if (title == null || title.isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST).entity("{\"message\":\"title is required\"}").build();
        }
        try {
            java.nio.file.Path uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
            Files.createDirectories(uploadPath);
            String ext = extractExtension(fileDetail.getFileName());
            String savedName = UUID.randomUUID() + ext;
            java.nio.file.Path target = uploadPath.resolve(savedName);
            Files.copy(fileInputStream, target, StandardCopyOption.REPLACE_EXISTING);

            CreateImageRequest request = new CreateImageRequest();
            request.setTitle(title);
            request.setDescription(description);
            request.setImagePath("/api/images/file/" + savedName);
            request.setTags(parseTags(tags));

            try {
                java.awt.image.BufferedImage buf = javax.imageio.ImageIO.read(target.toFile());
                if (buf != null) {
                    request.setWidth(buf.getWidth());
                    request.setHeight(buf.getHeight());
                }
            } catch (Exception ignored) {}

            long imageId = imageService.createImage(userId, request);
            return Response.ok("{\"imageId\":" + imageId + ",\"imagePath\":\"" + request.getImagePath() + "\"}").build();
        } catch (IOException e) {
            throw new RuntimeException("Failed to save file", e);
        }
    }

    @GET
    @Path("/file/{fileName}")
    public Response getImageFile(@PathParam("fileName") String fileName) {
        try {
            java.nio.file.Path filePath = Paths.get(uploadDir).toAbsolutePath().normalize().resolve(fileName).normalize();
            if (!Files.exists(filePath)) {
                return Response.status(Response.Status.NOT_FOUND).build();
            }
            StreamingOutput stream = output -> Files.copy(filePath, output);
            String contentType = Files.probeContentType(filePath);
            return Response.ok(stream, contentType == null ? MediaType.APPLICATION_OCTET_STREAM : contentType).build();
        } catch (IOException e) {
            throw new RuntimeException("Failed to read file", e);
        }
    }

    @GET
    @Path("/{imageId}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getImageDetail(@PathParam("imageId") Long imageId) {
        Long currentUserId = JwtAuthFilter.getCurrentUserId();
        List<Image> images = imageService.listImagesByIds(List.of(imageId), currentUserId);
        if (images.isEmpty()) {
            return Response.status(404).entity("{\"message\":\"图片不存在\"}").build();
        }
        return Response.ok(images.get(0)).build();
    }

    @GET
    @Path("/{imageId}/related")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getRelatedImages(@PathParam("imageId") Long imageId) {
        Long currentUserId = JwtAuthFilter.getCurrentUserId();
        return Response.ok(imageService.listRelatedImages(imageId, currentUserId)).build();
    }

    @POST
    @Path("/{imageId}/download")
    @Produces(MediaType.APPLICATION_JSON)
    public Response markDownloaded(@PathParam("imageId") Long imageId) {
        imageService.incrementDownload(imageId);
        return Response.ok("{\"message\":\"download count updated\"}").build();
    }

    @POST
    @Path("/auto-tag")
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    @Produces(MediaType.APPLICATION_JSON)
    public Response autoTag(
            @FormDataParam("file") InputStream fileInputStream,
            @FormDataParam("file") FormDataContentDisposition fileDetail
    ) {
        if (fileInputStream == null) {
            return Response.ok(Map.of("tags", List.of())).build();
        }
        try {
            byte[] bytes = fileInputStream.readAllBytes();
            List<String> tags = visionService.generateTags(bytes, fileDetail.getFileName());
            return Response.ok(Map.of("tags", tags)).build();
        } catch (IOException e) {
            return Response.ok(Map.of("tags", List.of())).build();
        }
    }

    private String extractExtension(String fileName) {
        int dot = fileName == null ? -1 : fileName.lastIndexOf('.');
        if (dot < 0) {
            return "";
        }
        return fileName.substring(dot);
    }

    private List<String> parseTags(String tags) {
        if (tags == null || tags.isBlank()) {
            return List.of();
        }
        return List.of(tags.split(",")).stream()
                .map(String::trim)
                .filter(v -> !v.isEmpty())
                .toList();
    }
}
