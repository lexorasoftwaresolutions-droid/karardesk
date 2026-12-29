package com.karar.desk.dto.response;

/** A stored file ready to be streamed back to the browser. */
public record DocumentContentResponse(String fileName, String contentType, byte[] content) {
}
