package com.passageai.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }

    public static NotFoundException scholarship(Object id) {
        return new NotFoundException("Scholarship not found: " + id);
    }

    public static NotFoundException country(Object id) {
        return new NotFoundException("Country not found: " + id);
    }
}
