package com.davidrdz.gymcrm.service;

import com.davidrdz.gymcrm.exception.ValidationException;

final class Validations {
    private Validations() {}

    static void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(field + " is required");
        }
    }

    static void requireNonNull(Object value, String field) {
        if (value == null) {
            throw new ValidationException(field + " is required");
        }
    }
}
