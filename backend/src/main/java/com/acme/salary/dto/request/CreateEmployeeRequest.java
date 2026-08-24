package com.acme.salary.dto.request;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record CreateEmployeeRequest(
    @NotBlank(message = "First name is required")
    @Size(max = 64, message = "First name must not exceed 64 characters")
    String firstName,

    @NotBlank(message = "Last name is required")
    @Size(max = 64, message = "Last name must not exceed 64 characters")
    String lastName,

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be a valid email address")
    @Size(max = 128, message = "Email must not exceed 128 characters")
    String email,

    @NotBlank(message = "Department is required")
    @Size(max = 64, message = "Department must not exceed 64 characters")
    String department,

    @NotBlank(message = "Country is required")
    @Size(min = 2, max = 3, message = "Country must be a 2 or 3-letter ISO code")
    String country,

    @NotBlank(message = "Role is required")
    @Size(max = 64, message = "Role must not exceed 64 characters")
    String role,

    @NotNull(message = "Salary is required")
    @DecimalMin(value = "0.01", message = "Salary must be greater than zero")
    @Digits(integer = 12, fraction = 2, message = "Salary must have up to 12 integer digits and 2 decimal places")
    BigDecimal salary,

    @NotBlank(message = "Currency is required")
    @Size(min = 3, max = 3, message = "Currency must be a 3-letter ISO 4217 code")
    String currency,

    Boolean active
) {
    public boolean isActive() {
        return active == null || active;
    }
}
