package com.passageai.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.context.request.ServletWebRequest;

class ApiExceptionHandlerTest {
    @Test
    void unexpectedErrorsReturnSafeStructuredResponse() {
        String requestId = UUID.randomUUID().toString();
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        request.addHeader("X-Request-Id", requestId);
        response.setHeader("X-Request-Id", requestId);
        ApiExceptionHandler handler = new ApiExceptionHandler();

        var result = handler.handleUnexpected(
                new IllegalStateException("private database detail"),
                new ServletWebRequest(request, response),
                response);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, result.getStatusCode());
        assertNotNull(result.getBody());
        assertEquals("INTERNAL_ERROR", result.getBody().code());
        assertEquals(requestId, result.getBody().requestId());
        assertNotNull(result.getBody().timestamp());
        assertFalse(result.getBody().details().contains("private database detail"));
    }
}
