package com.acme.salary.service.impl;

import com.acme.salary.dto.response.OutlierItem;
import com.acme.salary.dto.response.OutlierReportResponse;
import com.acme.salary.repository.EmployeeRepository;
import com.acme.salary.repository.projection.EmployeeSalaryProjection;
import com.acme.salary.service.ExchangeRateService;
import com.acme.salary.service.OutlierDetectionService;
import com.acme.salary.util.StatisticalMath;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class OutlierDetectionServiceImpl implements OutlierDetectionService {

    private final EmployeeRepository employeeRepository;
    private final ExchangeRateService exchangeRateService;

    public OutlierDetectionServiceImpl(EmployeeRepository employeeRepository,
                                       ExchangeRateService exchangeRateService) {
        this.employeeRepository = employeeRepository;
        this.exchangeRateService = exchangeRateService;
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "outlier-reports", key = "(#method != null ? #method.toUpperCase() : 'IQR') + '-' + (#threshold != null ? #threshold : 1.5) + '-' + (#targetCurrency != null ? #targetCurrency.toUpperCase() : 'USD')")
    public OutlierReportResponse detectOutliers(String method, Double threshold, String targetCurrency) {
        String effectiveMethod = (method != null && !method.isBlank()) ? method.trim().toUpperCase() : "IQR";
        String effectiveCurrency = (targetCurrency != null && !targetCurrency.isBlank()) ? targetCurrency.trim().toUpperCase() : "USD";
        double effectiveThreshold = (threshold != null && threshold > 0)
            ? threshold
            : ("Z_SCORE".equalsIgnoreCase(effectiveMethod) ? 2.5 : 1.5);

        List<EmployeeSalaryProjection> projections = employeeRepository.findAllProjectedByActiveTrue();
        if (projections.isEmpty()) {
            return OutlierReportResponse.empty(effectiveMethod, effectiveThreshold, effectiveCurrency);
        }

        // Map projections with normalized salaries in target currency
        List<ProjectedEmployeeData> employeeDataList = projections.stream()
            .map(p -> {
                BigDecimal normalized = convertSalary(p.getSalary(), p.getCurrency(), effectiveCurrency);
                String fullName = (p.getFirstName() != null ? p.getFirstName() : "") + " " + (p.getLastName() != null ? p.getLastName() : "");
                return new ProjectedEmployeeData(
                    p.getId(),
                    fullName.trim(),
                    p.getEmail(),
                    p.getDepartment(),
                    p.getCountry(),
                    p.getRole(),
                    p.getSalary(),
                    p.getCurrency(),
                    normalized
                );
            })
            .toList();

        // Group by department
        Map<String, List<ProjectedEmployeeData>> deptMap = employeeDataList.stream()
            .collect(Collectors.groupingBy(ProjectedEmployeeData::department));

        List<OutlierItem> detectedOutliers = new ArrayList<>();
        NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(Locale.US);

        for (Map.Entry<String, List<ProjectedEmployeeData>> entry : deptMap.entrySet()) {
            List<ProjectedEmployeeData> deptEmployees = entry.getValue();
            if (deptEmployees.size() < 3) {
                continue; // Skip small departments with insufficient sample size
            }

            double[] deptSalaries = deptEmployees.stream()
                .mapToDouble(e -> e.normalizedSalary().doubleValue())
                .sorted()
                .toArray();

            double median = StatisticalMath.calculateMedian(deptSalaries);
            double mean = StatisticalMath.calculateMean(deptSalaries);
            double stdDev = StatisticalMath.calculateStandardDeviation(deptSalaries, mean);
            double q1 = StatisticalMath.calculatePercentile(deptSalaries, 25.0);
            double q3 = StatisticalMath.calculatePercentile(deptSalaries, 75.0);
            double iqr = StatisticalMath.calculateIQR(deptSalaries);
            double lowerFence = StatisticalMath.calculateLowerFence(q1, iqr, effectiveThreshold);
            double upperFence = StatisticalMath.calculateUpperFence(q3, iqr, effectiveThreshold);

            for (ProjectedEmployeeData emp : deptEmployees) {
                double val = emp.normalizedSalary().doubleValue();

                if ("Z_SCORE".equalsIgnoreCase(effectiveMethod)) {
                    if (stdDev > 0.0001) {
                        double zScore = StatisticalMath.calculateZScore(val, mean, stdDev);
                        if (zScore > effectiveThreshold) {
                            detectedOutliers.add(new OutlierItem(
                                emp.id(),
                                emp.name(),
                                emp.email(),
                                emp.department(),
                                emp.country(),
                                emp.role(),
                                emp.rawSalary(),
                                emp.currency(),
                                emp.normalizedSalary(),
                                toBigDecimal(median),
                                toBigDecimal(lowerFence),
                                toBigDecimal(upperFence),
                                "UPPER_OUTLIER",
                                Math.round(zScore * 100.0) / 100.0,
                                String.format("Salary Z-Score (%.2f) exceeds threshold of %.2f", zScore, effectiveThreshold)
                            ));
                        } else if (zScore < -effectiveThreshold) {
                            detectedOutliers.add(new OutlierItem(
                                emp.id(),
                                emp.name(),
                                emp.email(),
                                emp.department(),
                                emp.country(),
                                emp.role(),
                                emp.rawSalary(),
                                emp.currency(),
                                emp.normalizedSalary(),
                                toBigDecimal(median),
                                toBigDecimal(lowerFence),
                                toBigDecimal(upperFence),
                                "LOWER_OUTLIER",
                                Math.round(Math.abs(zScore) * 100.0) / 100.0,
                                String.format("Salary Z-Score (%.2f) is below lower threshold of -%.2f", zScore, effectiveThreshold)
                            ));
                        }
                    }
                } else {
                    // Default IQR Detection
                    if (iqr > 0.0001) {
                        if (val > upperFence) {
                            double severity = (val - median) / iqr;
                            double ratio = upperFence > 0 ? (val / upperFence) : 1.0;
                            detectedOutliers.add(new OutlierItem(
                                emp.id(),
                                emp.name(),
                                emp.email(),
                                emp.department(),
                                emp.country(),
                                emp.role(),
                                emp.rawSalary(),
                                emp.currency(),
                                emp.normalizedSalary(),
                                toBigDecimal(median),
                                toBigDecimal(lowerFence),
                                toBigDecimal(upperFence),
                                "UPPER_OUTLIER",
                                Math.round(severity * 100.0) / 100.0,
                                String.format("Base salary is %.1fx higher than Department Upper Fence (%s)", ratio, currencyFormat.format(upperFence))
                            ));
                        } else if (val < lowerFence) {
                            double severity = (median - val) / iqr;
                            detectedOutliers.add(new OutlierItem(
                                emp.id(),
                                emp.name(),
                                emp.email(),
                                emp.department(),
                                emp.country(),
                                emp.role(),
                                emp.rawSalary(),
                                emp.currency(),
                                emp.normalizedSalary(),
                                toBigDecimal(median),
                                toBigDecimal(lowerFence),
                                toBigDecimal(upperFence),
                                "LOWER_OUTLIER",
                                Math.round(severity * 100.0) / 100.0,
                                String.format("Base salary is below Department Lower Fence (%s)", currencyFormat.format(lowerFence))
                            ));
                        }
                    }
                }
            }
        }

        detectedOutliers.sort(Comparator.comparingDouble(OutlierItem::severityScore).reversed());

        return new OutlierReportResponse(
            effectiveMethod,
            effectiveThreshold,
            effectiveCurrency,
            detectedOutliers.size(),
            detectedOutliers
        );
    }

    private BigDecimal convertSalary(BigDecimal rawSalary, String fromCurrency, String targetCurrency) {
        BigDecimal usdSalary = exchangeRateService.normalizeToUSD(rawSalary, fromCurrency);
        if ("USD".equalsIgnoreCase(targetCurrency)) {
            return usdSalary;
        }
        return exchangeRateService.convert(usdSalary, "USD", targetCurrency);
    }

    private BigDecimal toBigDecimal(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_EVEN);
    }

    private record ProjectedEmployeeData(
        Long id,
        String name,
        String email,
        String department,
        String country,
        String role,
        BigDecimal rawSalary,
        String currency,
        BigDecimal normalizedSalary
    ) {}
}
