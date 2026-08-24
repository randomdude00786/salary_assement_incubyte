package com.acme.salary.service;

import com.acme.salary.dto.request.CreateEmployeeRequest;
import com.acme.salary.dto.request.EmployeeFilterParams;
import com.acme.salary.dto.request.UpdateEmployeeRequest;
import com.acme.salary.dto.response.EmployeeResponse;
import com.acme.salary.dto.response.PageResponse;
import com.acme.salary.entity.Employee;
import com.acme.salary.exception.DuplicateEmailException;
import com.acme.salary.exception.ResourceNotFoundException;
import com.acme.salary.repository.EmployeeRepository;
import com.acme.salary.service.impl.EmployeeServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private ExchangeRateService exchangeRateService;

    @InjectMocks
    private EmployeeServiceImpl employeeService;

    private Employee sampleEmployee;

    @BeforeEach
    void setUp() {
        sampleEmployee = new Employee(
            "Sophia", "Chen", "sophia.chen@acme.corp", "Engineering", "USA",
            "Senior Software Engineer", new BigDecimal("150000.00"), "USD", true
        );
        sampleEmployee.setId(1L);
    }

    @Test
    @DisplayName("Should successfully retrieve paginated employees with normalized USD salaries")
    void testGetEmployees() {
        when(exchangeRateService.normalizeToUSD(any(BigDecimal.class), eq("USD")))
            .thenReturn(new BigDecimal("150000.00"));
        when(employeeRepository.findAll(any(Specification.class), any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of(sampleEmployee), PageRequest.of(0, 10), 1));

        PageResponse<EmployeeResponse> result = employeeService.getEmployees(EmployeeFilterParams.empty(), PageRequest.of(0, 10));

        assertThat(result.content()).hasSize(1);
        assertThat(result.content().get(0).email()).isEqualTo("sophia.chen@acme.corp");
        assertThat(result.content().get(0).normalizedSalaryUSD()).isEqualByComparingTo("150000.00");
    }

    @Test
    @DisplayName("Should get employee by ID successfully")
    void testGetEmployeeById_Success() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(sampleEmployee));
        when(exchangeRateService.normalizeToUSD(any(BigDecimal.class), eq("USD")))
            .thenReturn(new BigDecimal("150000.00"));

        EmployeeResponse response = employeeService.getEmployeeById(1L);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.firstName()).isEqualTo("Sophia");
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when employee ID does not exist")
    void testGetEmployeeById_NotFound() {
        when(employeeRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> employeeService.getEmployeeById(999L))
            .isInstanceOf(ResourceNotFoundException.class)
            .hasMessageContaining("Employee not found with id: '999'");
    }

    @Test
    @DisplayName("Should create employee successfully when email is unique")
    void testCreateEmployee_Success() {
        CreateEmployeeRequest request = new CreateEmployeeRequest(
            "Lucas", "Miller", "lucas.miller@acme.corp", "Product", "DEU",
            "Product Manager", new BigDecimal("95000.00"), "EUR", true
        );

        when(employeeRepository.existsByEmail("lucas.miller@acme.corp")).thenReturn(false);
        when(employeeRepository.save(any(Employee.class))).thenAnswer(invocation -> {
            Employee emp = invocation.getArgument(0);
            emp.setId(2L);
            return emp;
        });
        when(exchangeRateService.normalizeToUSD(any(BigDecimal.class), eq("EUR")))
            .thenReturn(new BigDecimal("103075.00"));

        EmployeeResponse response = employeeService.createEmployee(request);

        assertThat(response.id()).isEqualTo(2L);
        assertThat(response.email()).isEqualTo("lucas.miller@acme.corp");
        verify(employeeRepository).save(any(Employee.class));
    }

    @Test
    @DisplayName("Should throw DuplicateEmailException on create when email already exists")
    void testCreateEmployee_DuplicateEmail() {
        CreateEmployeeRequest request = new CreateEmployeeRequest(
            "Sophia", "Chen", "sophia.chen@acme.corp", "Engineering", "USA",
            "Senior Software Engineer", new BigDecimal("150000.00"), "USD", true
        );

        when(employeeRepository.existsByEmail("sophia.chen@acme.corp")).thenReturn(true);
        when(employeeRepository.findByEmail("sophia.chen@acme.corp")).thenReturn(Optional.of(sampleEmployee));

        assertThatThrownBy(() -> employeeService.createEmployee(request))
            .isInstanceOf(DuplicateEmailException.class)
            .hasMessageContaining("An employee with email 'sophia.chen@acme.corp' already exists");
    }

    @Test
    @DisplayName("Should update employee successfully")
    void testUpdateEmployee_Success() {
        UpdateEmployeeRequest request = new UpdateEmployeeRequest(
            "Sophia", "Chen", "sophia.chen.new@acme.corp", "Engineering", "USA",
            "Staff Software Engineer", new BigDecimal("190000.00"), "USD", true
        );

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(sampleEmployee));
        when(employeeRepository.existsByEmailAndIdNot("sophia.chen.new@acme.corp", 1L)).thenReturn(false);
        when(employeeRepository.save(any(Employee.class))).thenAnswer(inv -> inv.getArgument(0));
        when(exchangeRateService.normalizeToUSD(any(BigDecimal.class), eq("USD")))
            .thenReturn(new BigDecimal("190000.00"));

        EmployeeResponse response = employeeService.updateEmployee(1L, request);

        assertThat(response.role()).isEqualTo("Staff Software Engineer");
        assertThat(response.salary()).isEqualByComparingTo("190000.00");
    }

    @Test
    @DisplayName("Should perform soft delete (deactivate employee) on deleteEmployee")
    void testDeleteEmployee_SoftDelete() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(sampleEmployee));

        employeeService.deleteEmployee(1L);

        assertThat(sampleEmployee.isActive()).isFalse();
        verify(employeeRepository).save(sampleEmployee);
    }

    @Test
    @DisplayName("Should deactivate employee and return response on deactivateEmployee")
    void testDeactivateEmployee_Success() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(sampleEmployee));
        when(employeeRepository.save(any(Employee.class))).thenAnswer(inv -> inv.getArgument(0));
        when(exchangeRateService.normalizeToUSD(any(BigDecimal.class), eq("USD")))
            .thenReturn(new BigDecimal("150000.00"));

        EmployeeResponse response = employeeService.deactivateEmployee(1L);

        assertThat(response.active()).isFalse();
        assertThat(sampleEmployee.isActive()).isFalse();
        verify(employeeRepository).save(sampleEmployee);
    }
}

