package com.acme.salary.service;

import com.acme.salary.dto.response.OutlierReportResponse;

public interface OutlierDetectionService {

    OutlierReportResponse detectOutliers(String method, Double threshold, String targetCurrency);
}
