package com.acme.salary.service;

import com.acme.salary.dto.response.OutlierReportResponse;
import com.acme.salary.repository.EmployeeRepository;
import com.acme.salary.repository.projection.EmployeeSalaryProjection;
import com.acme.salary.service.impl.OutlierDetectionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OutlierDetectionServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private ExchangeRateService exchangeRateService;

    @InjectMocks
    private OutlierDetectionServiceImpl outlierDetectionService;

    private static class SimpleSalaryProjection implements EmployeeSalaryProjection {
        private final Long id;
        private final String firstName;
        private final String lastName;
        private final String email;
        private final BigDecimal salary;
        private final String currency;
        private final String department;

        SimpleSalaryProjection(Long id, String firstName, String lastName, String email,
                               BigDecimal salary, String currency, String department) {
            this.id = id;
            this.firstName = firstName;
            this.lastName = lastName;
            this.email = email;
            this.salary = salary;
            this.currency = currency;
            this.department = department;
        }

        @Override public Long getId() { return id; }
        @Override public String getFirstName() { return firstName; }
        @Override public String getLastName() { return lastName; }
        @Override public String getEmail() { return email; }
        @Override public BigDecimal getSalary() { return salary; }
        @Override public String getCurrency() { return currency; }
        @Override public String getDepartment() { return department; }
        @Override public String getCountry() { return "USA"; }
        @Override public String getRole() { return "Engineer"; }
        @Override public boolean isActive() { return true; }
    }

    @BeforeEach
    void setUp() {
        lenient().when(exchangeRateService.normalizeToUSD(any(BigDecimal.class), eq("USD")))
            .thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    @DisplayName("Should detect upper outlier in department using IQR algorithm")
    void testDetectOutliers_IQR() {
        EmployeeSalaryProjection p1 = new SimpleSalaryProjection(1L, "Alice", "Smith", "alice@acme.corp", new BigDecimal("100000.00"), "USD", "Engineering");
        EmployeeSalaryProjection p2 = new SimpleSalaryProjection(2L, "Bob", "Jones", "bob@acme.corp", new BigDecimal("105000.00"), "USD", "Engineering");
        EmployeeSalaryProjection p3 = new SimpleSalaryProjection(3L, "Charlie", "Brown", "charlie@acme.corp", new BigDecimal("110000.00"), "USD", "Engineering");
        EmployeeSalaryProjection p4 = new SimpleSalaryProjection(4L, "Outlier", "Dave", "dave@acme.corp", new BigDecimal("350000.00"), "USD", "Engineering"); // Anomaly

        when(employeeRepository.findAllProjectedByActiveTrue()).thenReturn(List.of(p1, p2, p3, p4));

        OutlierReportResponse report = outlierDetectionService.detectOutliers("IQR", 1.5, "USD");

        assertThat(report.detectionMethod()).isEqualTo("IQR");
        assertThat(report.totalOutliersDetected()).isGreaterThanOrEqualTo(1);
        assertThat(report.outliers().get(0).name()).isEqualTo("Outlier Dave");
        assertThat(report.outliers().get(0).anomalyType()).isEqualTo("UPPER_OUTLIER");
    }

    @Test
    @DisplayName("Should detect outlier using Z-Score algorithm")
    void testDetectOutliers_ZScore() {
        EmployeeSalaryProjection p1 = new SimpleSalaryProjection(1L, "Alice", "Smith", "alice@acme.corp", new BigDecimal("100000.00"), "USD", "Engineering");
        EmployeeSalaryProjection p2 = new SimpleSalaryProjection(2L, "Bob", "Jones", "bob@acme.corp", new BigDecimal("100000.00"), "USD", "Engineering");
        EmployeeSalaryProjection p3 = new SimpleSalaryProjection(3L, "Charlie", "Brown", "charlie@acme.corp", new BigDecimal("100000.00"), "USD", "Engineering");
        EmployeeSalaryProjection p4 = new SimpleSalaryProjection(4L, "Diana", "Prince", "diana@acme.corp", new BigDecimal("100000.00"), "USD", "Engineering");
        EmployeeSalaryProjection p5 = new SimpleSalaryProjection(5L, "Executive", "Eve", "eve@acme.corp", new BigDecimal("1000000.00"), "USD", "Engineering");

        when(employeeRepository.findAllProjectedByActiveTrue()).thenReturn(List.of(p1, p2, p3, p4, p5));

        OutlierReportResponse report = outlierDetectionService.detectOutliers("Z_SCORE", 1.5, "USD");

        assertThat(report.detectionMethod()).isEqualTo("Z_SCORE");
        assertThat(report.totalOutliersDetected()).isGreaterThanOrEqualTo(1);
        assertThat(report.outliers().get(0).name()).isEqualTo("Executive Eve");
    }
}
