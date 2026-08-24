package com.acme.salary.exception;

public class InvalidCurrencyException extends RuntimeException {
    public InvalidCurrencyException(String currencyCode) {
        super(String.format("Unsupported or invalid currency code: '%s'", currencyCode));
    }
}
