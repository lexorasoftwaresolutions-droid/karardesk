package com.propertyrenewal.manager.dto.response;

/** Every successful response is wrapped as { data, message } because the front-end reads response.data.data. */
public record ApiResponse<T>(T data, String message) {

    public static <T> ApiResponse<T> of(T data) {
        return new ApiResponse<>(data, "Success");
    }

    public static <T> ApiResponse<T> of(T data, String message) {
        return new ApiResponse<>(data, message);
    }
}
