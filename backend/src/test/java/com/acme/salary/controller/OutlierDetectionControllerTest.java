package com.acme.salary.controller;

import com.acme.salary.dto.response.OutlierItem;
import com.acme.salary.dto.response.OutlierReportResponse;
import com.acme.salary.exception.GlobalExceptionHandler;
import com.acme.salary.service.OutlierDetectionService;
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

@WebMvcTest(OutlierDetectionController.class)
@Import(GlobalExceptionHandler.class)
class OutlierDetectionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private OutlierDetectionService outlierDetectionService;

    @Test
    @DisplayName("GET /api/analytics/outliers - Should return 200 OK with detected anomalies")
    void testGetOutliers_Success() throws Exception {
        OutlierItem item = new OutlierItem(
            104L, "Alexander Vance", "alex.vance@acme.corp", "Support", "USA", "Specialist",
            new BigDecimal("345000.00"), "USD", new BigDecimal("345000.00"),
            new BigDecimal("62000.00"), new BigDecimal("35000.00"), new BigDecimal("98000.00"),
            "UPPER_OUTLIER", 3.82, "Salary exceeds upper fence"
        );

        OutlierReportResponse report = new OutlierReportResponse(
            "IQR", 1.5, "USD", 1, List.of(item)
        );

        when(outlierDetectionService.detectOutliers("IQR", 1.5, "USD")).thenReturn(report);

        mockMvc.perform(get("/api/analytics/outliers")
                .param("method", "IQR")
                .param("threshold", "1.5")
                .param("targetCurrency", "USD")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.detectionMethod", is("IQR")))
            .andExpect(jsonPath("$.totalOutliersDetected", is(1)))
            .andExpect(jsonPath("$.outliers[0].name", is("Alexander Vance")))
            .andExpect(jsonPath("$.outliers[0].anomalyType", is("UPPER_OUTLIER")));
    }
}
