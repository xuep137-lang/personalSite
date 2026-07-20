package com.yoursite.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor(staticName = "of")
public class ApiResponse<T> {
    private int code;
    private String message;
    private T data;

    public static <T> ApiResponse<T> success(T data) {
        return ApiResponse.of(200, "ok", data);
    }

    public static <T> ApiResponse<T> error(int code, String message) {
        return ApiResponse.of(code, message, null);
    }
}
