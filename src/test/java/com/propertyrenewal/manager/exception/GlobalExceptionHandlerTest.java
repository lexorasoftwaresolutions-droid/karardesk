package com.propertyrenewal.manager.exception;

import com.propertyrenewal.manager.dto.response.ErrorResponse;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    private void assertResponse(ResponseEntity<ErrorResponse> response, HttpStatus status, String message) {
        assertThat(response.getStatusCode()).isEqualTo(status);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().message()).isEqualTo(message);
    }

    @Test
    void notFoundReturns404() {
        assertResponse(handler.handleNotFound(new ResourceNotFoundException("Client not found")), HttpStatus.NOT_FOUND, "Client not found");
    }

    @Test
    void duplicateReturns409() {
        assertResponse(handler.handleDuplicate(new DuplicateResourceException("Already there")), HttpStatus.CONFLICT, "Already there");
    }

    @Test
    void businessRuleReturns400() {
        assertResponse(handler.handleBusinessRule(new BusinessRuleException("Not allowed")), HttpStatus.BAD_REQUEST, "Not allowed");
    }

    @Test
    void validationErrorsAreJoinedIntoOneMessage() throws Exception {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "request");
        bindingResult.addError(new FieldError("request", "ownerName", "Client name is required"));
        bindingResult.addError(new FieldError("request", "panNumber", "PAN format is ABCDE1234F"));
        MethodArgumentNotValidException exception = new MethodArgumentNotValidException(
                new org.springframework.core.MethodParameter(Object.class.getMethod("toString"), -1), bindingResult);

        assertResponse(handler.handleValidation(exception), HttpStatus.BAD_REQUEST,
                "Client name is required; PAN format is ABCDE1234F");
    }

    @Test
    void unreadableRequestReturns400() {
        assertThat(handler.handleUnreadableRequest(new RuntimeException("bad json")).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void badCredentialsReturns401WithGenericMessage() {
        assertResponse(handler.handleBadCredentials(new BadCredentialsException("x")), HttpStatus.UNAUTHORIZED, "Invalid username or password");
    }

    @Test
    void accessDeniedReturns403() {
        assertResponse(handler.handleAccessDenied(new AccessDeniedException("no")), HttpStatus.FORBIDDEN, "You do not have permission to do this.");
    }

    @Test
    void dataIntegrityReturns409() {
        assertThat(handler.handleDataIntegrity(new DataIntegrityViolationException("dup")).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void unexpectedErrorHidesInternalDetails() {
        assertResponse(handler.handleUnexpected(new IllegalStateException("secret detail")), HttpStatus.INTERNAL_SERVER_ERROR,
                "Something went wrong. Please try again later.");
    }


    @Test
    void uploadTooLargeReturns413() {
        assertResponse(handler.handleUploadTooLarge(new org.springframework.web.multipart.MaxUploadSizeExceededException(5)),
                HttpStatus.PAYLOAD_TOO_LARGE, "File is too large. Maximum size is 5 MB.");
    }

    @Test
    void missingFilePartReturns400() {
        assertResponse(handler.handleMissingFile(
                        new org.springframework.web.multipart.support.MissingServletRequestPartException("file")),
                HttpStatus.BAD_REQUEST, "Choose a PDF file to upload");
    }
}
