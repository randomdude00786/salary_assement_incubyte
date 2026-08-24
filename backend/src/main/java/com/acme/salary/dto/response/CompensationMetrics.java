package com.acme.salary.dto.response;

import java.math.BigDecimal;

public record CompensationMetrics(
    BigDecimal mean,
    BigDecimal median,
    BigDecimal standardDeviation,
    BigDecimal min,
    BigDecimal max,
    BigDecimal p25,
    BigDecimal p50,
    BigDecimal p75,
    BigDecimal p90
) {
    public static CompensationMetrics empty() {
        return new CompensationMetrics(
            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO
        );
    }
}
