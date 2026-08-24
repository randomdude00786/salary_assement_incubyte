package com.acme.salary.service;

import com.acme.salary.dto.request.CreateEmployeeRequest;
import com.acme.salary.dto.request.EmployeeFilterParams;
import com.acme.salary.dto.request.UpdateEmployeeRequest;
import com.acme.salary.dto.response.EmployeeMetadataResponse;
import com.acme.salary.dto.response.EmployeeResponse;
import com.acme.salary.dto.response.PageResponse;
import org.springframework.data.domain.Pageable;

public interface EmployeeService {

    PageResponse<EmployeeResponse> getEmployees(EmployeeFilterParams filters, Pageable pageable);

    EmployeeResponse getEmployeeById(Long id);

    EmployeeResponse createEmployee(CreateEmployeeRequest request);

    EmployeeResponse updateEmployee(Long id, UpdateEmployeeRequest request);

    EmployeeResponse deactivateEmployee(Long id);

    void deleteEmployee(Long id);

    EmployeeMetadataResponse getMetadata();
}
