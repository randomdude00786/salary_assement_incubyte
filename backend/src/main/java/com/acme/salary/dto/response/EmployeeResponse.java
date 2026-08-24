package com.acme.salary.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EmployeeResponse(
    Long id,
    String firstName,
    String lastName,
    String email,
    String department,
    String country,
    String role,
    BigDecimal salary,
    String currency,
    BigDecimal normalizedSalaryUSD,
    boolean active,
    LocalDateTime createdAt,
    LocalDateTime updatedAt,
    Integer version
) {}
