package com.acme.salary.dto.response;

import java.math.BigDecimal;

public record DepartmentSummary(
    String department,
    long headcount,
    BigDecimal meanSalary,
    BigDecimal medianSalary,
    BigDecimal p25Salary,
    BigDecimal p75Salary,
    BigDecimal totalPayroll
) {
}
