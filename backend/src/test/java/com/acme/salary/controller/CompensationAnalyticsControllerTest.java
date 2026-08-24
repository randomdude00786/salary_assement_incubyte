package com.acme.salary.controller;

import com.acme.salary.dto.response.CompensationMetrics;
import com.acme.salary.dto.response.CompensationSummaryResponse;
import com.acme.salary.dto.response.DepartmentSummary;
import com.acme.salary.exception.GlobalExceptionHandler;
import com.acme.salary.service.CompensationAnalyticsService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CompensationAnalyticsController.class)
@Import(GlobalExceptionHandler.class)
class CompensationAnalyticsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CompensationAnalyticsService compensationAnalyticsService;

    @Test
    @DisplayName("GET /api/analytics/compensation-summary - Should return 200 OK with summary statistics")
    void testGetCompensationSummary_Success() throws Exception {
        CompensationMetrics metrics = new CompensationMetrics(
            new BigDecimal("120000.00"), new BigDecimal("115000.00"), new BigDecimal("35000.00"),
            new BigDecimal("50000.00"), new BigDecimal("450000.00"),
            new BigDecimal("90000.00"), new BigDecimal("115000.00"),
            new BigDecimal("150000.00"), new BigDecimal("185000.00")
        );

        DepartmentSummary deptSummary = new DepartmentSummary(
            "Engineering", 3500, new BigDecimal("145000.00"), new BigDecimal("140000.00"),
            new BigDecimal("110000.00"), new BigDecimal("175000.00"), new BigDecimal("507500000.00")
        );

        CompensationSummaryResponse response = new CompensationSummaryResponse(
            "USD", 10000, new BigDecimal("1200000000.00"), metrics, List.of(deptSummary)
        );

        when(compensationAnalyticsService.getCompensationSummary("USD", null)).thenReturn(response);

        mockMvc.perform(get("/api/analytics/compensation-summary")
                .param("targetCurrency", "USD")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.targetCurrency", is("USD")))
            .andExpect(jsonPath("$.totalHeadcount", is(10000)))
            .andExpect(jsonPath("$.metrics.mean", is(120000.00)))
            .andExpect(jsonPath("$.metrics.median", is(115000.00)))
            .andExpect(jsonPath("$.departmentBreakdown", hasSize(1)))
            .andExpect(jsonPath("$.departmentBreakdown[0].department", is("Engineering")));
    }
}
