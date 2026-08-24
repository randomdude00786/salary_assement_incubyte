package com.acme.salary.service;

import com.acme.salary.entity.ExchangeRate;
import java.math.BigDecimal;
import java.util.Map;

public interface ExchangeRateService {

    /**
     * Retrieves the multiplication rate factor from source currency to USD base.
     */
    BigDecimal getRateToUSD(String sourceCurrency);

    /**
     * Converts a monetary amount from source currency to target currency.
     */
    BigDecimal convert(BigDecimal amount, String fromCurrency, String toCurrency);

    /**
     * Normalizes a local salary amount into USD base currency.
     */
    BigDecimal normalizeToUSD(BigDecimal localSalary, String currency);

    /**
     * Returns an unmodifiable map of all registered exchange rates relative to USD.
     */
    Map<String, BigDecimal> getAllRates();

    /**
     * Reloads and caches exchange rates from persistence.
     */
    void refreshRates();
}
