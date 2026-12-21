package com.agrms.backend.exception;

import java.util.Map;

public class DuplicateResourceException extends RuntimeException {

    private final String field;

    public DuplicateResourceException(String message) {
        this(message, null);
    }

    public DuplicateResourceException(String message, String field) {
        super(message);
        this.field = field;
    }

    public Map<String, String> getFieldErrors() {
        if (field == null || field.isBlank()) {
            return null;
        }
        return Map.of(field, getMessage());
    }
}
