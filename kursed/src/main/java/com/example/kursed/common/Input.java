package com.example.kursed.common;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

public final class Input {
    private static final char NULL_CHARACTER = '\0';
    private static final String INVALID_VALUE_PREFIX = "Недопустимое значение ";
    private static final String REQUIRED_VALUE_PREFIX = "Укажите ";

    private Input() {}

    public static String text(String value, int maxLength, String field) {
        if (value == null) {
            return null;
        }
        String trimmed = value.strip();
        if (trimmed.isEmpty() || trimmed.length() > maxLength || trimmed.indexOf(NULL_CHARACTER) >= 0) {
            throw invalid(INVALID_VALUE_PREFIX + field);
        }
        return trimmed;
    }

    public static String required(String value, int maxLength, String field) {
        if (value == null) {
            throw invalid(REQUIRED_VALUE_PREFIX + field);
        }
        return text(value, maxLength, field);
    }

    public static String orElse(String first, String fallback) {
        return first == null ? fallback : first;
    }

    public static UUID uuidOrNull(String value) {
        try {
            UUID id = UUID.fromString(value);
            return id.toString().equalsIgnoreCase(value) ? id : null;
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    public static ResponseStatusException invalid(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    public static ResponseStatusException missing(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }

    public static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
