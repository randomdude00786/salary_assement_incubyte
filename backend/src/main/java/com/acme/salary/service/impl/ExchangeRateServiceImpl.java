package com.acme.salary.service.impl;

import com.acme.salary.entity.ExchangeRate;
import com.acme.salary.repository.ExchangeRateRepository;
import com.acme.salary.service.ExchangeRateService;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ExchangeRateServiceImpl implements ExchangeRateService {

    private static final Logger log = LoggerFactory.getLogger(ExchangeRateServiceImpl.class);
    private static final String BASE_CURRENCY = "USD";

    private final ExchangeRateRepository exchangeRateRepository;
    private final Map<String, BigDecimal> rateCache = new ConcurrentHashMap<>();

    public ExchangeRateServiceImpl(ExchangeRateRepository exchangeRateRepository) {
        this.exchangeRateRepository = exchangeRateRepository;
    }

    @PostConstruct
    public void init() {
        // Fallback seed baseline rates in cache
        rateCache.put("USD", BigDecimal.ONE.setScale(8, RoundingMode.HALF_EVEN));
        rateCache.put("EUR", new BigDecimal("1.08500000"));
        rateCache.put("GBP", new BigDecimal("1.27200000"));
        rateCache.put("CHF", new BigDecimal("1.13500000"));
        rateCache.put("CAD", new BigDecimal("0.74200000"));
        rateCache.put("AUD", new BigDecimal("0.65500000"));
        rateCache.put("INR", new BigDecimal("0.01200000"));
        rateCache.put("JPY", new BigDecimal("0.00670000"));

        refreshRates();
    }

    @Override
    public void refreshRates() {
        try {
            List<ExchangeRate> rates = exchangeRateRepository.findByTargetCurrencyIgnoreCase(BASE_CURRENCY);
            for (ExchangeRate rate : rates) {
                rateCache.put(rate.getSourceCurrency().toUpperCase(), rate.getRate());
            }
            log.info("Exchange rate cache refreshed. Total cached rates: {}", rateCache.size());
        } catch (Exception e) {
            log.warn("Could not load exchange rates from database, using in-memory baseline: {}", e.getMessage());
        }
    }

    @Override
    public BigDecimal getRateToUSD(String sourceCurrency) {
        if (sourceCurrency == null || sourceCurrency.isBlank()) {
            return BigDecimal.ONE;
        }
        String currency = sourceCurrency.trim().toUpperCase();
        return rateCache.getOrDefault(currency, BigDecimal.ONE);
    }

    @Override
    public BigDecimal normalizeToUSD(BigDecimal localSalary, String currency) {
        if (localSalary == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_EVEN);
        }
        BigDecimal rate = getRateToUSD(currency);
        return localSalary.multiply(rate).setScale(2, RoundingMode.HALF_EVEN);
    }

    @Override
    public BigDecimal convert(BigDecimal amount, String fromCurrency, String toCurrency) {
        if (amount == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_EVEN);
        }
        if (fromCurrency == null || toCurrency == null || fromCurrency.equalsIgnoreCase(toCurrency)) {
            return amount.setScale(2, RoundingMode.HALF_EVEN);
        }

        BigDecimal fromRateToUSD = getRateToUSD(fromCurrency);
        BigDecimal toRateToUSD = getRateToUSD(toCurrency);

        if (toRateToUSD.compareTo(BigDecimal.ZERO) == 0) {
            throw new IllegalArgumentException("Cannot convert to currency with zero rate: " + toCurrency);
        }

        // Amount in USD = amount * fromRateToUSD
        // Amount in Target = (amount * fromRateToUSD) / toRateToUSD
        BigDecimal amountInUSD = amount.multiply(fromRateToUSD);
        return amountInUSD.divide(toRateToUSD, 2, RoundingMode.HALF_EVEN);
    }

    @Override
    public Map<String, BigDecimal> getAllRates() {
        return Collections.unmodifiableMap(rateCache);
    }
}
