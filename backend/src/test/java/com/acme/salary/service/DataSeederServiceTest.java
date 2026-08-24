package com.acme.salary.service;

import com.acme.salary.entity.Employee;
import com.acme.salary.repository.EmployeeRepository;
import com.acme.salary.repository.ExchangeRateRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class DataSeederServiceTest {

    @Autowired
    private DataSeederService dataSeederService;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private ExchangeRateRepository exchangeRateRepository;

    @Autowired
    private ExchangeRateService exchangeRateService;

    @BeforeEach
    void setUp() {
        employeeRepository.deleteAllInBatch();
        dataSeederService.seedExchangeRates();
    }

    @Test
    @DisplayName("Should seed exchange rates successfully with 8 reference currencies")
    void testSeedExchangeRates() {
        dataSeederService.seedExchangeRates();
        long rateCount = exchangeRateRepository.count();
        assertThat(rateCount).isGreaterThanOrEqualTo(8);

        Map<String, BigDecimal> allRates = exchangeRateService.getAllRates();
        assertThat(allRates).containsKeys("USD", "EUR", "GBP", "CHF", "CAD", "AUD", "INR", "JPY");
        assertThat(exchangeRateService.getRateToUSD("USD")).isEqualByComparingTo("1.00000000");
        assertThat(exchangeRateService.getRateToUSD("EUR")).isEqualByComparingTo("1.08500000");
    }

    @Test
    @DisplayName("Should verify that repository count reaches exactly 10,000 records with high performance")
    void testRepositoryCountReaches10000() {
        long startTime = System.currentTimeMillis();
        long seededCount = dataSeederService.seedEmployees(10000, 500, true);
        long duration = System.currentTimeMillis() - startTime;

        // Verify repository count reaches exactly 10,000
        assertThat(seededCount).isEqualTo(10000);
        long repoCount = employeeRepository.count();
        assertThat(repoCount).isEqualTo(10000L);

        System.out.println("Seeded 10,000 employees in: " + duration + " ms");
        assertThat(duration).as("Seeder should complete in under 3000 ms").isLessThan(3000L);

        // Verify deterministic record properties
        List<Employee> firstBatch = employeeRepository.findAll().stream().limit(5).toList();
        assertThat(firstBatch).isNotEmpty();
        Employee first = firstBatch.get(0);
        assertThat(first.getFirstName()).isNotEmpty();
        assertThat(first.getLastName()).isNotEmpty();
        assertThat(first.getEmail()).contains("@acme.corp");
        assertThat(first.getSalary()).isGreaterThan(BigDecimal.ZERO);
        assertThat(first.getCurrency()).isNotEmpty();

        // Verify multi-department distribution
        List<String> distinctDepts = employeeRepository.findDistinctDepartments();
        assertThat(distinctDepts).contains("Engineering", "Product", "Design", "Sales", "Marketing", "Finance", "Human Resources");

        // Verify multi-currency representation
        List<String> distinctCurrencies = employeeRepository.findDistinctCurrencies();
        assertThat(distinctCurrencies).contains("USD", "EUR", "GBP");
    }
}
