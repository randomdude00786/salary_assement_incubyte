package com.acme.salary.dto.response;

import java.math.BigDecimal;
import java.util.List;

public record CompensationSummaryResponse(
    String targetCurrency,
    long totalHeadcount,
    BigDecimal totalPayroll,
    CompensationMetrics metrics,
    List<DepartmentSummary> departmentBreakdown
) {
    public static CompensationSummaryResponse empty(String targetCurrency) {
        return new CompensationSummaryResponse(
            targetCurrency, 0L, BigDecimal.ZERO, CompensationMetrics.empty(), List.of()
        );
    }
}
