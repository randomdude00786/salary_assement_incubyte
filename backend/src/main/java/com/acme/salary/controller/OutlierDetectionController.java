package com.acme.salary.controller;

import com.acme.salary.dto.response.OutlierReportResponse;
import com.acme.salary.service.OutlierDetectionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping({"/api/analytics", "/api/v1/analytics"})
public class OutlierDetectionController {

    private final OutlierDetectionService outlierDetectionService;

    public OutlierDetectionController(OutlierDetectionService outlierDetectionService) {
        this.outlierDetectionService = outlierDetectionService;
    }

    @GetMapping("/outliers")
    public ResponseEntity<OutlierReportResponse> getOutliers(
            @RequestParam(name = "method", defaultValue = "IQR") String method,
            @RequestParam(name = "threshold", required = false) Double threshold,
            @RequestParam(name = "targetCurrency", defaultValue = "USD") String targetCurrency) {

        OutlierReportResponse response = outlierDetectionService.detectOutliers(method, threshold, targetCurrency);
        return ResponseEntity.ok(response);
    }
}
