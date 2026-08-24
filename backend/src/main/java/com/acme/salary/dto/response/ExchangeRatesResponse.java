package com.acme.salary.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

public record ExchangeRatesResponse(
    String baseCurrency,
    LocalDate effectiveDate,
    Map<String, BigDecimal> rates
) {
}
