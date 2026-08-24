package com.acme.salary.service;

import com.acme.salary.dto.response.CompensationSummaryResponse;
import com.acme.salary.repository.EmployeeRepository;
import com.acme.salary.repository.projection.EmployeeSalaryProjection;
import com.acme.salary.service.impl.CompensationAnalyticsServiceImpl;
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
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CompensationAnalyticsServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private ExchangeRateService exchangeRateService;

    @InjectMocks
    private CompensationAnalyticsServiceImpl compensationAnalyticsService;

    private static class SimpleSalaryProjection implements EmployeeSalaryProjection {
        private final Long id;
        private final BigDecimal salary;
        private final String currency;
        private final String department;

        SimpleSalaryProjection(Long id, BigDecimal salary, String currency, String department) {
            this.id = id;
            this.salary = salary;
            this.currency = currency;
            this.department = department;
        }

        @Override public Long getId() { return id; }
        @Override public String getFirstName() { return "Test"; }
        @Override public String getLastName() { return "User"; }
        @Override public String getEmail() { return "test@acme.corp"; }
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
        lenient().when(exchangeRateService.normalizeToUSD(any(BigDecimal.class), eq("GBP")))
            .thenAnswer(inv -> ((BigDecimal) inv.getArgument(0)).multiply(new BigDecimal("1.25")));
    }

    @Test
    @DisplayName("Should correctly calculate compensation summary and department breakdown")
    void testGetCompensationSummary_Success() {
        EmployeeSalaryProjection p1 = new SimpleSalaryProjection(1L, new BigDecimal("100000.00"), "USD", "Engineering");
        EmployeeSalaryProjection p2 = new SimpleSalaryProjection(2L, new BigDecimal("150000.00"), "USD", "Engineering");
        EmployeeSalaryProjection p3 = new SimpleSalaryProjection(3L, new BigDecimal("80000.00"), "GBP", "Sales"); // 80k * 1.25 = 100k USD

        when(employeeRepository.findAllProjectedByActiveTrue()).thenReturn(List.of(p1, p2, p3));

        CompensationSummaryResponse response = compensationAnalyticsService.getCompensationSummary("USD", null);

        assertThat(response.totalHeadcount()).isEqualTo(3);
        assertThat(response.totalPayroll()).isEqualByComparingTo("350000.00");
        assertThat(response.metrics().min()).isEqualByComparingTo("100000.00");
        assertThat(response.metrics().max()).isEqualByComparingTo("150000.00");
        assertThat(response.metrics().median()).isEqualByComparingTo("100000.00");
        assertThat(response.departmentBreakdown()).hasSize(2);
    }

    @Test
    @DisplayName("Should return empty summary when no active employees exist")
    void testGetCompensationSummary_Empty() {
        when(employeeRepository.findAllProjectedByActiveTrue()).thenReturn(List.of());

        CompensationSummaryResponse response = compensationAnalyticsService.getCompensationSummary("USD", null);

        assertThat(response.totalHeadcount()).isEqualTo(0);
        assertThat(response.totalPayroll()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(response.departmentBreakdown()).isEmpty();
    }

    @Test
    @DisplayName("Should filter analytics by department")
    void testGetCompensationSummary_WithDepartmentFilter() {
        EmployeeSalaryProjection p1 = new SimpleSalaryProjection(1L, new BigDecimal("100000.00"), "USD", "Engineering");
        when(employeeRepository.findProjectedByDepartmentIgnoreCaseAndActiveTrue("Engineering"))
            .thenReturn(List.of(p1));

        CompensationSummaryResponse response = compensationAnalyticsService.getCompensationSummary("USD", "Engineering");

        assertThat(response.totalHeadcount()).isEqualTo(1);
        assertThat(response.departmentBreakdown()).hasSize(1);
        assertThat(response.departmentBreakdown().get(0).department()).isEqualTo("Engineering");
    }
}
