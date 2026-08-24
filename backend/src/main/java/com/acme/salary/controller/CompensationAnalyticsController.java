package com.acme.salary.controller;

import com.acme.salary.dto.response.CompensationSummaryResponse;
import com.acme.salary.service.CompensationAnalyticsService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping({"/api/analytics", "/api/v1/analytics"})
public class CompensationAnalyticsController {

    private final CompensationAnalyticsService compensationAnalyticsService;

    public CompensationAnalyticsController(CompensationAnalyticsService compensationAnalyticsService) {
        this.compensationAnalyticsService = compensationAnalyticsService;
    }

    @GetMapping("/compensation-summary")
    public ResponseEntity<CompensationSummaryResponse> getCompensationSummary(
            @RequestParam(name = "targetCurrency", defaultValue = "USD") String targetCurrency,
            @RequestParam(name = "department", required = false) String department) {

        CompensationSummaryResponse response = compensationAnalyticsService.getCompensationSummary(targetCurrency, department);
        return ResponseEntity.ok(response);
    }
}
