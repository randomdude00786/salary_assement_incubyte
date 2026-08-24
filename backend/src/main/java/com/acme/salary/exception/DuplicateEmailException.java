package com.acme.salary.exception;

public class DuplicateEmailException extends RuntimeException {
    public DuplicateEmailException(String message) {
        super(message);
    }

    public DuplicateEmailException(String email, Long existingId) {
        super(String.format("An employee with email '%s' already exists (ID: %d)", email, existingId));
    }
}
