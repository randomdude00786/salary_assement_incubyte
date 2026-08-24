package com.acme.salary.dto.request;

import java.math.BigDecimal;

public record EmployeeFilterParams(
    String name,
    String department,
    String country,
    String role,
    String currency,
    Boolean active,
    BigDecimal minSalary,
    BigDecimal maxSalary,
    String search
) {
    public static EmployeeFilterParams empty() {
        return new EmployeeFilterParams(null, null, null, null, null, null, null, null, null);
    }
}
