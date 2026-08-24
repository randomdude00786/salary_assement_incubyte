package com.acme.salary.controller;

import com.acme.salary.dto.request.CreateEmployeeRequest;
import com.acme.salary.dto.request.EmployeeFilterParams;
import com.acme.salary.dto.request.UpdateEmployeeRequest;
import com.acme.salary.dto.response.EmployeeMetadataResponse;
import com.acme.salary.dto.response.EmployeeResponse;
import com.acme.salary.dto.response.PageResponse;
import com.acme.salary.service.EmployeeService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.math.BigDecimal;
import java.net.URI;

@RestController
@RequestMapping({"/api/employees", "/api/v1/employees"})
public class EmployeeController {

    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @GetMapping
    public ResponseEntity<PageResponse<EmployeeResponse>> getEmployees(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            @RequestParam(name = "sortBy", defaultValue = "id") String sortBy,
            @RequestParam(name = "sortDir", defaultValue = "asc") String sortDir,
            @RequestParam(name = "name", required = false) String name,
            @RequestParam(name = "department", required = false) String department,
            @RequestParam(name = "country", required = false) String country,
            @RequestParam(name = "role", required = false) String role,
            @RequestParam(name = "currency", required = false) String currency,
            @RequestParam(name = "active", required = false) Boolean active,
            @RequestParam(name = "minSalary", required = false) BigDecimal minSalary,
            @RequestParam(name = "maxSalary", required = false) BigDecimal maxSalary,
            @RequestParam(name = "search", required = false) String search) {

        int boundedSize = Math.max(1, Math.min(size, 100));
        Sort.Direction direction = "desc".equalsIgnoreCase(sortDir) ? Sort.Direction.DESC : Sort.Direction.ASC;
        Sort sort = Sort.by(direction, sanitizeSortProperty(sortBy));
        Pageable pageable = PageRequest.of(Math.max(0, page), boundedSize, sort);

        EmployeeFilterParams filters = new EmployeeFilterParams(
            name, department, country, role, currency, active, minSalary, maxSalary, search
        );

        PageResponse<EmployeeResponse> response = employeeService.getEmployees(filters, pageable);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<EmployeeResponse> getEmployeeById(@PathVariable("id") Long id) {
        EmployeeResponse response = employeeService.getEmployeeById(id);
        return ResponseEntity.ok(response);
    }

    @PostMapping
    public ResponseEntity<EmployeeResponse> createEmployee(@Valid @RequestBody CreateEmployeeRequest request) {
        EmployeeResponse created = employeeService.createEmployee(request);
        URI location = ServletUriComponentsBuilder
            .fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(created.id())
            .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<EmployeeResponse> updateEmployee(
            @PathVariable("id") Long id,
            @Valid @RequestBody UpdateEmployeeRequest request) {
        EmployeeResponse updated = employeeService.updateEmployee(id, request);
        return ResponseEntity.ok(updated);
    }

    @PatchMapping("/{id}/deactivate")
    public ResponseEntity<EmployeeResponse> deactivateEmployee(@PathVariable("id") Long id) {
        EmployeeResponse deactivated = employeeService.deactivateEmployee(id);
        return ResponseEntity.ok(deactivated);
    }

    @PostMapping("/{id}/deactivate")
    public ResponseEntity<EmployeeResponse> deactivateEmployeePost(@PathVariable("id") Long id) {
        EmployeeResponse deactivated = employeeService.deactivateEmployee(id);
        return ResponseEntity.ok(deactivated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteEmployee(@PathVariable("id") Long id) {
        employeeService.deleteEmployee(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/metadata")
    public ResponseEntity<EmployeeMetadataResponse> getMetadata() {
        EmployeeMetadataResponse metadata = employeeService.getMetadata();
        return ResponseEntity.ok(metadata);
    }

    private String sanitizeSortProperty(String sortBy) {
        if (sortBy == null || sortBy.isBlank()) {
            return "id";
        }
        return switch (sortBy.toLowerCase()) {
            case "firstname", "first_name" -> "firstName";
            case "lastname", "last_name" -> "lastName";
            case "email" -> "email";
            case "department" -> "department";
            case "country" -> "country";
            case "role" -> "role";
            case "salary" -> "salary";
            case "currency" -> "currency";
            case "active" -> "active";
            case "createdat", "created_at" -> "createdAt";
            default -> "id";
        };
    }
}
