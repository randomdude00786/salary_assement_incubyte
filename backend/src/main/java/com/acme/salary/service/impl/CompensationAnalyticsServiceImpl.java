package com.acme.salary.service.impl;

import com.acme.salary.dto.response.CompensationMetrics;
import com.acme.salary.dto.response.CompensationSummaryResponse;
import com.acme.salary.dto.response.DepartmentSummary;
import com.acme.salary.repository.EmployeeRepository;
import com.acme.salary.repository.projection.EmployeeSalaryProjection;
import com.acme.salary.service.CompensationAnalyticsService;
import com.acme.salary.service.ExchangeRateService;
import com.acme.salary.util.StatisticalMath;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class CompensationAnalyticsServiceImpl implements CompensationAnalyticsService {

    private final EmployeeRepository employeeRepository;
    private final ExchangeRateService exchangeRateService;

    public CompensationAnalyticsServiceImpl(EmployeeRepository employeeRepository,
                                            ExchangeRateService exchangeRateService) {
        this.employeeRepository = employeeRepository;
        this.exchangeRateService = exchangeRateService;
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "compensation-analytics", key = "(#targetCurrency != null ? #targetCurrency.toUpperCase() : 'USD') + '-' + (#department != null ? #department.toLowerCase() : 'ALL')")
    public CompensationSummaryResponse getCompensationSummary(String targetCurrency, String department) {
        String effectiveTargetCurrency = (targetCurrency != null && !targetCurrency.isBlank())
            ? targetCurrency.trim().toUpperCase()
            : "USD";

        List<EmployeeSalaryProjection> projections;
        if (department != null && !department.isBlank()) {
            projections = employeeRepository.findProjectedByDepartmentIgnoreCaseAndActiveTrue(department.trim());
        } else {
            projections = employeeRepository.findAllProjectedByActiveTrue();
        }

        if (projections.isEmpty()) {
            return CompensationSummaryResponse.empty(effectiveTargetCurrency);
        }

        // Map and convert to target currency
        List<ConvertedRecord> records = new ArrayList<>(projections.size());
        BigDecimal totalPayroll = BigDecimal.ZERO;

        for (EmployeeSalaryProjection proj : projections) {
            BigDecimal converted = convertSalary(proj.getSalary(), proj.getCurrency(), effectiveTargetCurrency);
            records.add(new ConvertedRecord(proj.getDepartment(), converted));
            totalPayroll = totalPayroll.add(converted);
        }

        double[] allSalaries = records.stream()
            .mapToDouble(r -> r.amount().doubleValue())
            .sorted()
            .toArray();

        double mean = StatisticalMath.calculateMean(allSalaries);
        double median = StatisticalMath.calculateMedian(allSalaries);
        double stdDev = StatisticalMath.calculateStandardDeviation(allSalaries, mean);
        double min = allSalaries[0];
        double max = allSalaries[allSalaries.length - 1];
        double p25 = StatisticalMath.calculatePercentile(allSalaries, 25.0);
        double p50 = StatisticalMath.calculatePercentile(allSalaries, 50.0);
        double p75 = StatisticalMath.calculatePercentile(allSalaries, 75.0);
        double p90 = StatisticalMath.calculatePercentile(allSalaries, 90.0);

        CompensationMetrics metrics = new CompensationMetrics(
            toBigDecimal(mean),
            toBigDecimal(median),
            toBigDecimal(stdDev),
            toBigDecimal(min),
            toBigDecimal(max),
            toBigDecimal(p25),
            toBigDecimal(p50),
            toBigDecimal(p75),
            toBigDecimal(p90)
        );

        // Group by department
        Map<String, List<Double>> deptGroups = records.stream()
            .collect(Collectors.groupingBy(
                ConvertedRecord::department,
                TreeMap::new,
                Collectors.mapping(r -> r.amount().doubleValue(), Collectors.toList())
            ));

        List<DepartmentSummary> departmentBreakdown = new ArrayList<>();
        for (Map.Entry<String, List<Double>> entry : deptGroups.entrySet()) {
            String deptName = entry.getKey();
            List<Double> deptSalList = entry.getValue();
            double[] deptSalaries = deptSalList.stream().mapToDouble(Double::doubleValue).sorted().toArray();

            double dMean = StatisticalMath.calculateMean(deptSalaries);
            double dMedian = StatisticalMath.calculateMedian(deptSalaries);
            double dP25 = StatisticalMath.calculatePercentile(deptSalaries, 25.0);
            double dP75 = StatisticalMath.calculatePercentile(deptSalaries, 75.0);
            double dTotal = Arrays.stream(deptSalaries).sum();

            departmentBreakdown.add(new DepartmentSummary(
                deptName,
                deptSalaries.length,
                toBigDecimal(dMean),
                toBigDecimal(dMedian),
                toBigDecimal(dP25),
                toBigDecimal(dP75),
                toBigDecimal(dTotal)
            ));
        }

        return new CompensationSummaryResponse(
            effectiveTargetCurrency,
            projections.size(),
            totalPayroll.setScale(2, RoundingMode.HALF_EVEN),
            metrics,
            departmentBreakdown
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

    private record ConvertedRecord(String department, BigDecimal amount) {}
}
