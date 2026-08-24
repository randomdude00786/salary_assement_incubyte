package com.acme.salary.dto.response;

import java.math.BigDecimal;

public record CurrencyConversionResponse(
    BigDecimal originalAmount,
    String fromCurrency,
    String toCurrency,
    BigDecimal exchangeRate,
    BigDecimal convertedAmount
) {
}
