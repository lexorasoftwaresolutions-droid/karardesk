package com.propertyrenewal.manager.dto.request;

/** An uploaded file as the service layer sees it (kept free of web types such as MultipartFile). */
public record DocumentUploadRequest(String fileName, String contentType, byte[] content) {
}
