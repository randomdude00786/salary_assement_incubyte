package com.acme.salary.controller;

import com.acme.salary.dto.request.CurrencyConversionRequest;
import com.acme.salary.dto.response.CurrencyConversionResponse;
import com.acme.salary.dto.response.ExchangeRatesResponse;
import com.acme.salary.service.ExchangeRateService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping({"/api/exchange-rates", "/api/v1/exchange-rates"})
public class ExchangeRateController {

    private final ExchangeRateService exchangeRateService;

    public ExchangeRateController(ExchangeRateService exchangeRateService) {
        this.exchangeRateService = exchangeRateService;
    }

    @GetMapping
    public ResponseEntity<ExchangeRatesResponse> getAllRates() {
        Map<String, BigDecimal> rates = exchangeRateService.getAllRates();
        ExchangeRatesResponse response = new ExchangeRatesResponse(
            "USD",
            LocalDate.now(),
            rates
        );
        return ResponseEntity.ok(response);
    }

    @PostMapping("/convert")
    public ResponseEntity<CurrencyConversionResponse> convertCurrency(
            @Valid @RequestBody CurrencyConversionRequest request) {

        BigDecimal converted = exchangeRateService.convert(
            request.amount(),
            request.fromCurrency(),
            request.toCurrency()
        );

        BigDecimal fromRateUSD = exchangeRateService.getRateToUSD(request.fromCurrency());
        BigDecimal toRateUSD = exchangeRateService.getRateToUSD(request.toCurrency());
        BigDecimal effectiveRate = fromRateUSD.divide(toRateUSD, 8, java.math.RoundingMode.HALF_EVEN);

        CurrencyConversionResponse response = new CurrencyConversionResponse(
            request.amount(),
            request.fromCurrency().toUpperCase(),
            request.toCurrency().toUpperCase(),
            effectiveRate,
            converted
        );

        return ResponseEntity.ok(response);
    }
}
