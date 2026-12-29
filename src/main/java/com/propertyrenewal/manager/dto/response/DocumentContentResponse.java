package com.propertyrenewal.manager.dto.response;

/** A stored file ready to be streamed back to the browser. */
public record DocumentContentResponse(String fileName, String contentType, byte[] content) {
}
