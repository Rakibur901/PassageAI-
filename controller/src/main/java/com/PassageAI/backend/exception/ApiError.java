package com.PassageAI.backend.exception;

import java.time.Instant;
import java.util.Map;
import org.springframework.http.HttpStatus;

/**
 * Single response shape for every API error.
 *
 * <p>{@code fieldErrors} is {@code null} when the error is not a validation error.</p>
 */
public record ApiError(
        String timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> fieldErrors) {

    public static ApiError of(HttpStatus status, String message, String path) {
        return of(status, message, path, null);
    }

    public static ApiError of(HttpStatus status, String message, String path,
                              Map<String, String> fieldErrors) {
        return new ApiError(
                Instant.now().toString(),
                status.value(),
                status.getReasonPhrase(),
                message,
                path,
                fieldErrors);
    }
}
