package com.acme.salary.repository;

import com.acme.salary.entity.Employee;
import com.acme.salary.repository.projection.EmployeeSalaryProjection;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class EmployeeRepositoryTest {

    @Autowired
    private EmployeeRepository employeeRepository;

    @BeforeEach
    void setUp() {
        employeeRepository.deleteAll();

        Employee emp1 = new Employee("Alice", "Johnson", "alice.johnson@acme.corp", "Engineering", "USA", "Senior Software Engineer", new BigDecimal("145000.00"), "USD", true);
        Employee emp2 = new Employee("Bob", "Smith", "bob.smith@acme.corp", "Engineering", "GBR", "Staff Software Engineer", new BigDecimal("110000.00"), "GBP", true);
        Employee emp3 = new Employee("Charlie", "Brown", "charlie.brown@acme.corp", "Sales", "USA", "Account Executive", new BigDecimal("85000.00"), "USD", true);
        Employee emp4 = new Employee("Diana", "Prince", "diana.prince@acme.corp", "Marketing", "DEU", "Marketing Director", new BigDecimal("95000.00"), "EUR", false);

        employeeRepository.saveAll(List.of(emp1, emp2, emp3, emp4));
    }

    @Test
    @DisplayName("Should successfully persist and find employee by ID")
    void testSaveAndFindById() {
        Employee emp = new Employee("Eva", "Green", "eva.green@acme.corp", "Design", "FRA", "Lead Product Designer", new BigDecimal("88000.00"), "EUR", true);
        Employee saved = employeeRepository.save(emp);

        assertThat(saved.getId()).isNotNull();
        Optional<Employee> found = employeeRepository.findById(saved.getId());
        assertThat(found).isPresent();
        assertThat(found.get().getEmail()).isEqualTo("eva.green@acme.corp");
        assertThat(found.get().getSalary()).isEqualByComparingTo("88000.00");
    }

    @Test
    @DisplayName("Should find employee by unique email")
    void testFindByEmail() {
        Optional<Employee> found = employeeRepository.findByEmail("alice.johnson@acme.corp");
        assertThat(found).isPresent();
        assertThat(found.get().getFirstName()).isEqualTo("Alice");
        assertThat(found.get().getDepartment()).isEqualTo("Engineering");
    }

    @Test
    @DisplayName("Should correctly check email existence")
    void testExistsByEmail() {
        assertThat(employeeRepository.existsByEmail("bob.smith@acme.corp")).isTrue();
        assertThat(employeeRepository.existsByEmail("nonexistent@acme.corp")).isFalse();
    }

    @Test
    @DisplayName("Should retrieve only active employees")
    void testFindByActiveTrue() {
        List<Employee> activeEmployees = employeeRepository.findByActiveTrue();
        assertThat(activeEmployees).hasSize(3);
        assertThat(activeEmployees).extracting(Employee::getEmail)
                .containsExactlyInAnyOrder("alice.johnson@acme.corp", "bob.smith@acme.corp", "charlie.brown@acme.corp");
    }

    @Test
    @DisplayName("Should filter active employees by department case-insensitively")
    void testFindByDepartmentIgnoreCaseAndActiveTrue() {
        List<Employee> engineering = employeeRepository.findByDepartmentIgnoreCaseAndActiveTrue("engineering");
        assertThat(engineering).hasSize(2);
        assertThat(engineering).extracting(Employee::getLastName)
                .containsExactlyInAnyOrder("Johnson", "Smith");
    }

    @Test
    @DisplayName("Should retrieve scalar projections with salary and currency")
    void testFindAllProjectedByActiveTrue() {
        List<EmployeeSalaryProjection> projections = employeeRepository.findAllProjectedByActiveTrue();
        assertThat(projections).hasSize(3);
        assertThat(projections).extracting(EmployeeSalaryProjection::getDepartment)
                .contains("Engineering", "Sales");
    }

    @Test
    @DisplayName("Should dynamically filter employees using JPA Specification (department and country)")
    void testDynamicSpecifications_DepartmentAndCountry() {
        Specification<Employee> spec = EmployeeSpecification.withFilters(
                null, "Engineering", "USA", null, null, true, null, null, null
        );

        Page<Employee> page = employeeRepository.findAll(spec, PageRequest.of(0, 10, Sort.by("id").ascending()));
        assertThat(page.getTotalElements()).isEqualTo(1);
        assertThat(page.getContent().get(0).getEmail()).isEqualTo("alice.johnson@acme.corp");
    }

    @Test
    @DisplayName("Should dynamically filter employees by name")
    void testDynamicSpecifications_NameFilter() {
        Specification<Employee> spec = EmployeeSpecification.withFilters(
                "Alice", null, null, null, null, null, null, null, null
        );

        List<Employee> matches = employeeRepository.findAll(spec);
        assertThat(matches).hasSize(1);
        assertThat(matches.get(0).getFirstName()).isEqualTo("Alice");
    }

    @Test
    @DisplayName("Should search across firstName, lastName, and email substrings")
    void testDynamicSpecifications_SearchSubstring() {
        Specification<Employee> spec = EmployeeSpecification.withFilters(
                null, null, null, null, null, null, null, null, "smith"
        );

        List<Employee> matches = employeeRepository.findAll(spec);
        assertThat(matches).hasSize(1);
        assertThat(matches.get(0).getLastName()).isEqualTo("Smith");
    }

    @Test
    @DisplayName("Should filter by salary ranges")
    void testDynamicSpecifications_SalaryRange() {
        Specification<Employee> spec = EmployeeSpecification.withFilters(
                null, null, null, null, null, true, new BigDecimal("100000.00"), new BigDecimal("150000.00"), null
        );

        List<Employee> matches = employeeRepository.findAll(spec);
        assertThat(matches).hasSize(2);
        assertThat(matches).extracting(Employee::getLastName)
                .containsExactlyInAnyOrder("Johnson", "Smith");
    }

    @Test
    @DisplayName("Should retrieve distinct departments, countries, roles, and currencies")
    void testDistinctQueries() {
        List<String> depts = employeeRepository.findDistinctDepartments();
        assertThat(depts).containsExactly("Engineering", "Sales");

        List<String> countries = employeeRepository.findDistinctCountries();
        assertThat(countries).containsExactly("GBR", "USA");

        List<String> currencies = employeeRepository.findDistinctCurrencies();
        assertThat(currencies).containsExactly("GBP", "USD");
    }
}
