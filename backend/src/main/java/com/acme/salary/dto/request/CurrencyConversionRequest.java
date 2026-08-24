package com.acme.salary.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record CurrencyConversionRequest(
    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
    BigDecimal amount,

    @NotBlank(message = "Source currency is required")
    @Size(min = 3, max = 3, message = "From currency must be a 3-letter ISO code")
    String fromCurrency,

    @NotBlank(message = "Target currency is required")
    @Size(min = 3, max = 3, message = "To currency must be a 3-letter ISO code")
    String toCurrency
) {
}
