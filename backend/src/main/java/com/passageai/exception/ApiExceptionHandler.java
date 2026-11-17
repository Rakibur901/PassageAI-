package com.passageai.exception;

import java.time.Instant;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;

import jakarta.servlet.http.HttpServletResponse;

@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger logger = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> handleValidation(
            MethodArgumentNotValidException exception, WebRequest request, HttpServletResponse response) {
        String details = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .findFirst()
                .orElse("Request validation failed");
        return error(
                HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Request validation failed", details, request, response);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> handleUnexpected(
            Exception exception, WebRequest request, HttpServletResponse response) {
        String requestId = response.getHeader("X-Request-Id");
        logger.error("Unhandled request error (requestId={})", requestId, exception);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "An unexpected error occurred", "Contact support with the request ID.", request, response);
    }

    private ResponseEntity<ApiError> error(
            HttpStatus status, String code, String message, String details, WebRequest request) {
        return error(status, code, message, details, request, null);
    }

    private ResponseEntity<ApiError> error(
            HttpStatus status,
            String code,
            String message,
            String details,
            WebRequest request,
            HttpServletResponse response) {
        String requestId = response == null ? null : response.getHeader("X-Request-Id");
        if (requestId == null || requestId.isBlank()) {
            requestId = request.getHeader("X-Request-Id");
        }
        if (requestId == null || requestId.isBlank()) {
            requestId = UUID.randomUUID().toString();
        }
        return ResponseEntity.status(status)
                .body(new ApiError(code, message, details, requestId, Instant.now()));
    }

    public record ApiError(String code, String message, String details, String requestId, Instant timestamp) {}
}
