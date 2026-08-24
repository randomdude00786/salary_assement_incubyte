package com.acme.salary.service;

import com.acme.salary.dto.response.CompensationSummaryResponse;

public interface CompensationAnalyticsService {

    CompensationSummaryResponse getCompensationSummary(String targetCurrency, String department);
}
