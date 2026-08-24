package com.acme.salary.controller;

import com.acme.salary.dto.request.CreateEmployeeRequest;
import com.acme.salary.dto.request.UpdateEmployeeRequest;
import com.acme.salary.dto.response.EmployeeMetadataResponse;
import com.acme.salary.dto.response.EmployeeResponse;
import com.acme.salary.dto.response.PageResponse;
import com.acme.salary.exception.DuplicateEmailException;
import com.acme.salary.exception.GlobalExceptionHandler;
import com.acme.salary.exception.ResourceNotFoundException;
import com.acme.salary.service.EmployeeService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(EmployeeController.class)
@Import(GlobalExceptionHandler.class)
class EmployeeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private EmployeeService employeeService;

    private EmployeeResponse createSampleResponse(Long id, String email) {
        return new EmployeeResponse(
            id, "Alice", "Smith", email, "Engineering", "USA",
            "Senior Engineer", new BigDecimal("140000.00"), "USD",
            new BigDecimal("140000.00"), true,
            LocalDateTime.now(), LocalDateTime.now(), 0
        );
    }

    @Test
    @DisplayName("GET /api/v1/employees - Should return 200 OK with paginated list")
    void testGetEmployees_Success() throws Exception {
        EmployeeResponse sample = createSampleResponse(1L, "alice.smith@acme.corp");
        PageResponse<EmployeeResponse> pageResponse = new PageResponse<>(
            List.of(sample), 0, 20, 1, 1, true, true
        );

        when(employeeService.getEmployees(any(), any())).thenReturn(pageResponse);

        mockMvc.perform(get("/api/v1/employees")
                .param("page", "0")
                .param("size", "20")
                .param("department", "Engineering")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(1)))
            .andExpect(jsonPath("$.content[0].email", is("alice.smith@acme.corp")))
            .andExpect(jsonPath("$.totalElements", is(1)))
            .andExpect(jsonPath("$.totalPages", is(1)));
    }

    @Test
    @DisplayName("GET /api/v1/employees/{id} - Should return 200 OK when found")
    void testGetEmployeeById_Found() throws Exception {
        EmployeeResponse sample = createSampleResponse(1L, "alice.smith@acme.corp");
        when(employeeService.getEmployeeById(1L)).thenReturn(sample);

        mockMvc.perform(get("/api/v1/employees/1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id", is(1)))
            .andExpect(jsonPath("$.firstName", is("Alice")))
            .andExpect(jsonPath("$.department", is("Engineering")));
    }

    @Test
    @DisplayName("GET /api/v1/employees/{id} - Should return 404 Not Found when missing")
    void testGetEmployeeById_NotFound() throws Exception {
        when(employeeService.getEmployeeById(999L))
            .thenThrow(new ResourceNotFoundException("Employee", "id", 999L));

        mockMvc.perform(get("/api/v1/employees/999"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status", is(404)))
            .andExpect(jsonPath("$.error", is("Not Found")))
            .andExpect(jsonPath("$.message", containsString("Employee not found with id: '999'")));
    }

    @Test
    @DisplayName("POST /api/v1/employees - Should return 201 Created on valid request")
    void testCreateEmployee_Success() throws Exception {
        CreateEmployeeRequest request = new CreateEmployeeRequest(
            "Bob", "Jones", "bob.jones@acme.corp", "Sales", "GBR",
            "Account Exec", new BigDecimal("80000.00"), "GBP", true
        );
        EmployeeResponse created = createSampleResponse(2L, "bob.jones@acme.corp");

        when(employeeService.createEmployee(any(CreateEmployeeRequest.class))).thenReturn(created);

        mockMvc.perform(post("/api/v1/employees")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", containsString("/api/v1/employees/2")))
            .andExpect(jsonPath("$.id", is(2)))
            .andExpect(jsonPath("$.email", is("bob.jones@acme.corp")));
    }

    @Test
    @DisplayName("POST /api/v1/employees - Should return 400 Bad Request on invalid fields")
    void testCreateEmployee_ValidationFailure() throws Exception {
        CreateEmployeeRequest invalidRequest = new CreateEmployeeRequest(
            "", "", "invalid-email-format", "", "",
            "", new BigDecimal("-500.00"), "TOOLONG", true
        );

        mockMvc.perform(post("/api/v1/employees")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidRequest)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status", is(400)))
            .andExpect(jsonPath("$.validationErrors", not(empty())));
    }

    @Test
    @DisplayName("POST /api/v1/employees - Should return 409 Conflict on duplicate email")
    void testCreateEmployee_DuplicateEmail() throws Exception {
        CreateEmployeeRequest request = new CreateEmployeeRequest(
            "Alice", "Smith", "alice.smith@acme.corp", "Engineering", "USA",
            "Senior Engineer", new BigDecimal("140000.00"), "USD", true
        );

        when(employeeService.createEmployee(any(CreateEmployeeRequest.class)))
            .thenThrow(new DuplicateEmailException("alice.smith@acme.corp", 1L));

        mockMvc.perform(post("/api/v1/employees")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status", is(409)))
            .andExpect(jsonPath("$.message", containsString("already exists")));
    }

    @Test
    @DisplayName("PUT /api/v1/employees/{id} - Should return 200 OK on valid update")
    void testUpdateEmployee_Success() throws Exception {
        UpdateEmployeeRequest request = new UpdateEmployeeRequest(
            "Alice", "Smith", "alice.smith@acme.corp", "Engineering", "USA",
            "Staff Engineer", new BigDecimal("180000.00"), "USD", true
        );
        EmployeeResponse updated = createSampleResponse(1L, "alice.smith@acme.corp");

        when(employeeService.updateEmployee(eq(1L), any(UpdateEmployeeRequest.class))).thenReturn(updated);

        mockMvc.perform(put("/api/v1/employees/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id", is(1)));
    }

    @Test
    @DisplayName("DELETE /api/v1/employees/{id} - Should return 204 No Content on delete")
    void testDeleteEmployee_Success() throws Exception {
        doNothing().when(employeeService).deleteEmployee(1L);

        mockMvc.perform(delete("/api/v1/employees/1"))
            .andExpect(status().isNoContent());

        verify(employeeService).deleteEmployee(1L);
    }

    @Test
    @DisplayName("GET /api/employees - Should return 200 OK with filtered paginated employees")
    void testGetEmployees_WithFiltersAndPagination() throws Exception {
        EmployeeResponse sample = createSampleResponse(1L, "alice.smith@acme.corp");
        PageResponse<EmployeeResponse> pageResponse = new PageResponse<>(
            List.of(sample), 0, 10, 1, 1, true, true
        );

        when(employeeService.getEmployees(any(), any())).thenReturn(pageResponse);

        mockMvc.perform(get("/api/employees")
                .param("page", "0")
                .param("size", "10")
                .param("sortBy", "lastName")
                .param("sortDir", "asc")
                .param("name", "Alice")
                .param("department", "Engineering")
                .param("country", "USA")
                .param("role", "Senior Engineer")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(1)))
            .andExpect(jsonPath("$.content[0].firstName", is("Alice")))
            .andExpect(jsonPath("$.content[0].department", is("Engineering")))
            .andExpect(jsonPath("$.content[0].country", is("USA")))
            .andExpect(jsonPath("$.content[0].role", is("Senior Engineer")))
            .andExpect(jsonPath("$.totalElements", is(1)))
            .andExpect(jsonPath("$.pageSize", is(10)));
    }

    @Test
    @DisplayName("PATCH /api/employees/{id}/deactivate - Should return 200 OK with active=false")
    void testDeactivateEmployee_Success() throws Exception {
        EmployeeResponse deactivated = new EmployeeResponse(
            1L, "Alice", "Smith", "alice.smith@acme.corp", "Engineering", "USA",
            "Senior Engineer", new BigDecimal("140000.00"), "USD",
            new BigDecimal("140000.00"), false,
            LocalDateTime.now(), LocalDateTime.now(), 1
        );

        when(employeeService.deactivateEmployee(1L)).thenReturn(deactivated);

        mockMvc.perform(patch("/api/employees/1/deactivate")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id", is(1)))
            .andExpect(jsonPath("$.active", is(false)));

        verify(employeeService).deactivateEmployee(1L);
    }

    @Test
    @DisplayName("DELETE /api/employees/{id} - Should return 204 No Content on soft delete")
    void testDeleteEmployee_ApiAlias() throws Exception {
        doNothing().when(employeeService).deleteEmployee(1L);

        mockMvc.perform(delete("/api/employees/1"))
            .andExpect(status().isNoContent());

        verify(employeeService).deleteEmployee(1L);
    }

    @Test
    @DisplayName("POST /api/employees - Should return 201 Created on /api/employees alias")
    void testCreateEmployee_ApiAlias() throws Exception {
        CreateEmployeeRequest request = new CreateEmployeeRequest(
            "Bob", "Jones", "bob.jones@acme.corp", "Sales", "GBR",
            "Account Exec", new BigDecimal("80000.00"), "GBP", true
        );
        EmployeeResponse created = createSampleResponse(2L, "bob.jones@acme.corp");

        when(employeeService.createEmployee(any(CreateEmployeeRequest.class))).thenReturn(created);

        mockMvc.perform(post("/api/employees")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id", is(2)))
            .andExpect(jsonPath("$.email", is("bob.jones@acme.corp")));
    }

    @Test
    @DisplayName("PUT /api/employees/{id} - Should return 200 OK on /api/employees alias")
    void testUpdateEmployee_ApiAlias() throws Exception {
        UpdateEmployeeRequest request = new UpdateEmployeeRequest(
            "Alice", "Smith", "alice.smith@acme.corp", "Engineering", "USA",
            "Staff Engineer", new BigDecimal("180000.00"), "USD", true
        );
        EmployeeResponse updated = createSampleResponse(1L, "alice.smith@acme.corp");

        when(employeeService.updateEmployee(eq(1L), any(UpdateEmployeeRequest.class))).thenReturn(updated);

        mockMvc.perform(put("/api/employees/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id", is(1)));
    }

    @Test
    @DisplayName("GET /api/v1/employees/metadata - Should return 200 OK with distinct reference values")
    void testGetMetadata_Success() throws Exception {
        EmployeeMetadataResponse metadata = new EmployeeMetadataResponse(
            List.of("Engineering", "Sales"),
            List.of("GBR", "USA"),
            List.of("Account Exec", "Senior Engineer"),
            List.of("GBP", "USD"),
            10000L,
            9500L
        );

        when(employeeService.getMetadata()).thenReturn(metadata);

        mockMvc.perform(get("/api/v1/employees/metadata"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.departments", hasSize(2)))
            .andExpect(jsonPath("$.totalHeadcount", is(10000)))
            .andExpect(jsonPath("$.activeHeadcount", is(9500)));
    }
}
