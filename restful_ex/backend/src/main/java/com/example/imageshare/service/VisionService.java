package com.example.imageshare.service;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Base64;
import java.util.List;
import java.util.Map;

public class VisionService {

    private static final String API_KEY = System.getenv().getOrDefault("VISION_API_KEY", "");
    private static final String API_URL = "https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions";
    private static final String MODEL = "qwen3.6-flash";
    private static final HttpClient client = HttpClient.newHttpClient();
    private static final ObjectMapper mapper = new ObjectMapper();

    public List<String> generateTags(byte[] imageBytes, String fileName) {
        if (API_KEY.isEmpty()) return List.of();
        try {
            String contentType = guessContentType(fileName);
            String b64 = Base64.getEncoder().encodeToString(imageBytes);
            String dataUri = "data:" + contentType + ";base64," + b64;

            Map<String, Object> body = Map.of(
                "model", MODEL,
                "messages", List.of(
                    Map.of("role", "user", "content", List.of(
                        Map.of("type", "image_url", "image_url", Map.of("url", dataUri)),
                        Map.of("type", "text", "text", "请分析这张图片的内容，返回3-8个描述性中文标签，以JSON字符串数组格式返回，例如：[\"风景\",\"日落\",\"海滩\"]。只返回JSON数组，不要其他内容。")
                    ))
                ),
                "max_tokens", 200
            );

            String json = mapper.writeValueAsString(body);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(API_URL))
                    .header("Authorization", "Bearer " + API_KEY)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            Map<String, Object> result = mapper.readValue(response.body(), Map.class);
            List<Map<String, Object>> choices = (List<Map<String, Object>>) result.get("choices");
            if (choices != null && !choices.isEmpty()) {
                Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
                String content = (String) message.get("content");
                if (content != null) {
                    content = content.trim();
                    if (content.startsWith("```")) {
                        content = content.replaceAll("```json|```", "").trim();
                    }
                    try {
                        return mapper.readValue(content, List.class);
                    } catch (Exception e) {
                        return List.of();
                    }
                }
            }
        } catch (Exception e) {
            // AI failure should not block upload
        }
        return List.of();
    }

    private String guessContentType(String fileName) {
        if (fileName == null) return "image/jpeg";
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".gif")) return "image/gif";
        if (lower.endsWith(".webp")) return "image/webp";
        return "image/jpeg";
    }
}
