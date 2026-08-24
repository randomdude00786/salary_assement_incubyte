package com.acme.salary.dto.response;

import java.util.List;

public record OutlierReportResponse(
    String detectionMethod,
    double multiplierThreshold,
    String targetCurrency,
    int totalOutliersDetected,
    List<OutlierItem> outliers
) {
    public static OutlierReportResponse empty(String method, double threshold, String targetCurrency) {
        return new OutlierReportResponse(method, threshold, targetCurrency, 0, List.of());
    }
}
