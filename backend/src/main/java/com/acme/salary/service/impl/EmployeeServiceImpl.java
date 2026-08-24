package com.acme.salary.service.impl;

import com.acme.salary.dto.request.CreateEmployeeRequest;
import com.acme.salary.dto.request.EmployeeFilterParams;
import com.acme.salary.dto.request.UpdateEmployeeRequest;
import com.acme.salary.dto.response.EmployeeMetadataResponse;
import com.acme.salary.dto.response.EmployeeResponse;
import com.acme.salary.dto.response.PageResponse;
import com.acme.salary.entity.Employee;
import com.acme.salary.exception.DuplicateEmailException;
import com.acme.salary.exception.ResourceNotFoundException;
import com.acme.salary.repository.EmployeeRepository;
import com.acme.salary.repository.EmployeeSpecification;
import com.acme.salary.service.EmployeeService;
import com.acme.salary.service.ExchangeRateService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class EmployeeServiceImpl implements EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final ExchangeRateService exchangeRateService;

    public EmployeeServiceImpl(EmployeeRepository employeeRepository,
                               ExchangeRateService exchangeRateService) {
        this.employeeRepository = employeeRepository;
        this.exchangeRateService = exchangeRateService;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<EmployeeResponse> getEmployees(EmployeeFilterParams filters, Pageable pageable) {
        EmployeeFilterParams params = (filters != null) ? filters : EmployeeFilterParams.empty();

        Specification<Employee> spec = EmployeeSpecification.withFilters(
            params.name(),
            params.department(),
            params.country(),
            params.role(),
            params.currency(),
            params.active(),
            params.minSalary(),
            params.maxSalary(),
            params.search()
        );

        Page<Employee> page = employeeRepository.findAll(spec, pageable);
        Page<EmployeeResponse> mappedPage = page.map(this::mapToResponse);

        return PageResponse.from(mappedPage);
    }

    @Override
    @Transactional(readOnly = true)
    public EmployeeResponse getEmployeeById(Long id) {
        Employee employee = employeeRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", id));
        return mapToResponse(employee);
    }

    @Override
    @Transactional
    @CacheEvict(value = {"compensation-analytics", "outlier-reports"}, allEntries = true)
    public EmployeeResponse createEmployee(CreateEmployeeRequest request) {
        String email = request.email().trim().toLowerCase();
        if (employeeRepository.existsByEmail(email)) {
            Employee existing = employeeRepository.findByEmail(email).orElse(null);
            Long existingId = existing != null ? existing.getId() : null;
            throw new DuplicateEmailException(email, existingId);
        }

        String currency = request.currency().trim().toUpperCase();
        String country = request.country().trim().toUpperCase();

        Employee employee = new Employee(
            request.firstName().trim(),
            request.lastName().trim(),
            email,
            request.department().trim(),
            country,
            request.role().trim(),
            request.salary(),
            currency,
            request.isActive()
        );

        Employee saved = employeeRepository.save(employee);
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    @CacheEvict(value = {"compensation-analytics", "outlier-reports"}, allEntries = true)
    public EmployeeResponse updateEmployee(Long id, UpdateEmployeeRequest request) {
        Employee employee = employeeRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", id));

        String email = request.email().trim().toLowerCase();
        if (employeeRepository.existsByEmailAndIdNot(email, id)) {
            throw new DuplicateEmailException(email, id);
        }

        String currency = request.currency().trim().toUpperCase();
        String country = request.country().trim().toUpperCase();

        employee.setFirstName(request.firstName().trim());
        employee.setLastName(request.lastName().trim());
        employee.setEmail(email);
        employee.setDepartment(request.department().trim());
        employee.setCountry(country);
        employee.setRole(request.role().trim());
        employee.setSalary(request.salary());
        employee.setCurrency(currency);
        employee.setActive(request.active());

        Employee updated = employeeRepository.save(employee);
        return mapToResponse(updated);
    }

    @Override
    @Transactional
    @CacheEvict(value = {"compensation-analytics", "outlier-reports"}, allEntries = true)
    public EmployeeResponse deactivateEmployee(Long id) {
        Employee employee = employeeRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", id));
        employee.setActive(false);
        Employee updated = employeeRepository.save(employee);
        return mapToResponse(updated);
    }

    @Override
    @Transactional
    @CacheEvict(value = {"compensation-analytics", "outlier-reports"}, allEntries = true)
    public void deleteEmployee(Long id) {
        Employee employee = employeeRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", id));
        // Soft delete / deactivation as per ADR 04
        employee.setActive(false);
        employeeRepository.save(employee);
    }

    @Override
    @Transactional(readOnly = true)
    public EmployeeMetadataResponse getMetadata() {
        List<String> departments = employeeRepository.findDistinctDepartments();
        List<String> countries = employeeRepository.findDistinctCountries();
        List<String> roles = employeeRepository.findDistinctRoles();
        List<String> currencies = employeeRepository.findDistinctCurrencies();
        long totalHeadcount = employeeRepository.count();
        long activeHeadcount = employeeRepository.countByActiveTrue();

        return new EmployeeMetadataResponse(
            departments,
            countries,
            roles,
            currencies,
            totalHeadcount,
            activeHeadcount
        );
    }

    private EmployeeResponse mapToResponse(Employee employee) {
        BigDecimal normalizedUSD = exchangeRateService.normalizeToUSD(
            employee.getSalary(),
            employee.getCurrency()
        );

        return new EmployeeResponse(
            employee.getId(),
            employee.getFirstName(),
            employee.getLastName(),
            employee.getEmail(),
            employee.getDepartment(),
            employee.getCountry(),
            employee.getRole(),
            employee.getSalary(),
            employee.getCurrency(),
            normalizedUSD,
            employee.isActive(),
            employee.getCreatedAt(),
            employee.getUpdatedAt(),
            employee.getVersion()
        );
    }
}
