package com.propertyrenewal.manager.exception;

/** The record does not exist, or belongs to a different organization (which looks the same to the caller). */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
