package com.acme.salary.controller;

import com.acme.salary.dto.request.CurrencyConversionRequest;
import com.acme.salary.exception.GlobalExceptionHandler;
import com.acme.salary.service.ExchangeRateService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.Map;

import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ExchangeRateController.class)
@Import(GlobalExceptionHandler.class)
class ExchangeRateControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ExchangeRateService exchangeRateService;

    @Test
    @DisplayName("GET /api/exchange-rates - Should return 200 OK with all registered exchange rates")
    void testGetAllRates_Success() throws Exception {
        when(exchangeRateService.getAllRates()).thenReturn(Map.of(
            "USD", new BigDecimal("1.00000000"),
            "EUR", new BigDecimal("1.08500000"),
            "GBP", new BigDecimal("1.27200000")
        ));

        mockMvc.perform(get("/api/exchange-rates")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.baseCurrency", is("USD")))
            .andExpect(jsonPath("$.rates.EUR", is(1.08500000)))
            .andExpect(jsonPath("$.rates.GBP", is(1.27200000)));
    }

    @Test
    @DisplayName("POST /api/exchange-rates/convert - Should return 200 OK on valid conversion")
    void testConvertCurrency_Success() throws Exception {
        CurrencyConversionRequest request = new CurrencyConversionRequest(
            new BigDecimal("1000.00"), "EUR", "USD"
        );

        when(exchangeRateService.getRateToUSD("EUR")).thenReturn(new BigDecimal("1.08500000"));
        when(exchangeRateService.getRateToUSD("USD")).thenReturn(new BigDecimal("1.00000000"));
        when(exchangeRateService.convert(new BigDecimal("1000.00"), "EUR", "USD"))
            .thenReturn(new BigDecimal("1085.00"));

        mockMvc.perform(post("/api/exchange-rates/convert")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.fromCurrency", is("EUR")))
            .andExpect(jsonPath("$.toCurrency", is("USD")))
            .andExpect(jsonPath("$.convertedAmount", is(1085.00)));
    }

    @Test
    @DisplayName("POST /api/exchange-rates/convert - Should return 400 Bad Request on invalid payload")
    void testConvertCurrency_ValidationFailure() throws Exception {
        CurrencyConversionRequest invalidRequest = new CurrencyConversionRequest(
            null, "", "TOOLONG"
        );

        mockMvc.perform(post("/api/exchange-rates/convert")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidRequest)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status", is(400)));
    }
}
