package com.acme.salary.dto.response;

import java.math.BigDecimal;

public record OutlierItem(
    Long id,
    String name,
    String email,
    String department,
    String country,
    String role,
    BigDecimal rawSalary,
    String currency,
    BigDecimal normalizedSalary,
    BigDecimal departmentMedian,
    BigDecimal departmentLowerFence,
    BigDecimal departmentUpperFence,
    String anomalyType,
    double severityScore,
    String reason
) {
}
