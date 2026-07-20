package com.yoursite.controller;

import com.yoursite.dto.ApiResponse;
import com.yoursite.service.FileService;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletResponse;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class FileController {

    private final FileService fileService;

    public FileController(FileService fileService) {
        this.fileService = fileService;
    }

    @PostMapping("/upload/image")
    public ApiResponse<Map<String, String>> uploadImage(@RequestParam("file") MultipartFile file,
                                                         @AuthenticationPrincipal Long userId) {
        String url = fileService.upload(file);
        return ApiResponse.success(Map.of("url", url));
    }

    @GetMapping("/files/{key}")
    public void getFile(@PathVariable String key, HttpServletResponse response) {
        try (InputStream is = fileService.getFile(key);
             OutputStream os = response.getOutputStream()) {
            response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
            is.transferTo(os);
        } catch (Exception e) {
            response.setStatus(404);
        }
    }
}
