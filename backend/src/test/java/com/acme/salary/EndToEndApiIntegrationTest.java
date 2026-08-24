package com.acme.salary;

import com.acme.salary.dto.request.CreateEmployeeRequest;
import com.acme.salary.dto.request.CurrencyConversionRequest;
import com.acme.salary.dto.request.UpdateEmployeeRequest;
import com.acme.salary.dto.response.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class EndToEndApiIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private ObjectMapper objectMapper;

    private HttpClient httpClient;

    @BeforeEach
    void setUp() {
        httpClient = HttpClient.newHttpClient();
    }

    private String baseUrl() {
        return "http://localhost:" + port;
    }

    private static Long createdEmployeeId;

    @Test
    @Order(1)
    @DisplayName("1. Actuator Health - GET /actuator/health")
    void testActuatorHealth() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(baseUrl() + "/actuator/health"))
            .GET()
            .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);

        Map body = objectMapper.readValue(response.body(), Map.class);
        assertThat(body.get("status")).isEqualTo("UP");
    }

    @Test
    @Order(2)
    @DisplayName("2. Exchange Rates List - GET /api/exchange-rates")
    void testGetExchangeRates() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(baseUrl() + "/api/exchange-rates"))
            .GET()
            .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);

        ExchangeRatesResponse body = objectMapper.readValue(response.body(), ExchangeRatesResponse.class);
        assertThat(body.baseCurrency()).isEqualTo("USD");
        assertThat(body.rates()).containsKeys("USD", "EUR", "GBP", "JPY", "INR", "CAD", "AUD", "CHF");
    }

    @Test
    @Order(3)
    @DisplayName("3. Currency Conversion - POST /api/exchange-rates/convert")
    void testConvertCurrency() throws Exception {
        CurrencyConversionRequest convRequest = new CurrencyConversionRequest(
            new BigDecimal("1000.00"), "EUR", "USD"
        );

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(baseUrl() + "/api/exchange-rates/convert"))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(convRequest)))
            .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);

        CurrencyConversionResponse body = objectMapper.readValue(response.body(), CurrencyConversionResponse.class);
        assertThat(body.fromCurrency()).isEqualTo("EUR");
        assertThat(body.toCurrency()).isEqualTo("USD");
        assertThat(body.convertedAmount()).isGreaterThan(new BigDecimal("1000.00"));
    }

    @Test
    @Order(4)
    @DisplayName("4. Create Employee - POST /api/employees")
    void testCreateEmployee() throws Exception {
        CreateEmployeeRequest createReq = new CreateEmployeeRequest(
            "Marcus", "Aurelius", "marcus.aurelius@acme.corp", "Leadership", "ITA",
            "Chief Executive", new BigDecimal("350000.00"), "EUR", true
        );

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(baseUrl() + "/api/employees"))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(createReq)))
            .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(201);
        assertThat(response.headers().firstValue("Location")).isPresent();

        EmployeeResponse body = objectMapper.readValue(response.body(), EmployeeResponse.class);
        assertThat(body.id()).isNotNull();
        assertThat(body.firstName()).isEqualTo("Marcus");
        assertThat(body.email()).isEqualTo("marcus.aurelius@acme.corp");
        assertThat(body.active()).isTrue();

        createdEmployeeId = body.id();
    }

    @Test
    @Order(5)
    @DisplayName("5. Create Employee Validation Failure - POST /api/employees (400 Bad Request)")
    void testCreateEmployee_ValidationFailure() throws Exception {
        CreateEmployeeRequest invalidRequest = new CreateEmployeeRequest(
            "", "", "invalid-email", "", "", "", new BigDecimal("-100.00"), "TOOLONG", true
        );

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(baseUrl() + "/api/employees"))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(invalidRequest)))
            .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(400);

        ApiErrorResponse error = objectMapper.readValue(response.body(), ApiErrorResponse.class);
        assertThat(error.status()).isEqualTo(400);
        assertThat(error.validationErrors()).isNotEmpty();
    }

    @Test
    @Order(6)
    @DisplayName("6. Create Duplicate Employee - POST /api/employees (409 Conflict)")
    void testCreateEmployee_DuplicateEmail() throws Exception {
        CreateEmployeeRequest duplicateRequest = new CreateEmployeeRequest(
            "Marcus", "Aurelius", "marcus.aurelius@acme.corp", "Leadership", "ITA",
            "Chief Executive", new BigDecimal("350000.00"), "EUR", true
        );

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(baseUrl() + "/api/employees"))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(duplicateRequest)))
            .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(409);

        ApiErrorResponse error = objectMapper.readValue(response.body(), ApiErrorResponse.class);
        assertThat(error.status()).isEqualTo(409);
    }

    @Test
    @Order(7)
    @DisplayName("7. Get Employee by ID - GET /api/employees/{id}")
    void testGetEmployeeById() throws Exception {
        assertThat(createdEmployeeId).isNotNull();

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(baseUrl() + "/api/employees/" + createdEmployeeId))
            .GET()
            .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);

        EmployeeResponse body = objectMapper.readValue(response.body(), EmployeeResponse.class);
        assertThat(body.id()).isEqualTo(createdEmployeeId);
        assertThat(body.email()).isEqualTo("marcus.aurelius@acme.corp");
    }

    @Test
    @Order(8)
    @DisplayName("8. Get Employee by ID Not Found - GET /api/employees/99999 (404 Not Found)")
    void testGetEmployeeById_NotFound() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(baseUrl() + "/api/employees/99999"))
            .GET()
            .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(404);

        ApiErrorResponse error = objectMapper.readValue(response.body(), ApiErrorResponse.class);
        assertThat(error.status()).isEqualTo(404);
    }

    @Test
    @Order(9)
    @DisplayName("9. Update Employee - PUT /api/employees/{id}")
    void testUpdateEmployee() throws Exception {
        assertThat(createdEmployeeId).isNotNull();

        UpdateEmployeeRequest updateReq = new UpdateEmployeeRequest(
            "Marcus", "Aurelius", "marcus.aurelius.updated@acme.corp", "Executive Office", "ITA",
            "Senior Executive Officer", new BigDecimal("400000.00"), "EUR", true
        );

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(baseUrl() + "/api/employees/" + createdEmployeeId))
            .header("Content-Type", "application/json")
            .PUT(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(updateReq)))
            .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);

        EmployeeResponse body = objectMapper.readValue(response.body(), EmployeeResponse.class);
        assertThat(body.department()).isEqualTo("Executive Office");
        assertThat(body.role()).isEqualTo("Senior Executive Officer");
        assertThat(body.salary()).isEqualByComparingTo("400000.00");
    }

    @Test
    @Order(10)
    @DisplayName("10. List Employees Paginated & Filtered - GET /api/employees")
    void testGetEmployeesPaginated() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(baseUrl() + "/api/employees?page=0&size=10&department=Executive%20Office&sortBy=id&sortDir=asc"))
            .GET()
            .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);

        PageResponse<EmployeeResponse> body = objectMapper.readValue(response.body(),
            objectMapper.getTypeFactory().constructParametricType(PageResponse.class, EmployeeResponse.class));

        assertThat(body.content()).isNotEmpty();
        assertThat(body.totalElements()).isGreaterThanOrEqualTo(1);
    }

    @Test
    @Order(11)
    @DisplayName("11. Filter Employees by Name - GET /api/employees?name=Marcus")
    void testGetEmployeesByNameFilter() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(baseUrl() + "/api/employees?name=Marcus"))
            .GET()
            .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);

        PageResponse<EmployeeResponse> body = objectMapper.readValue(response.body(),
            objectMapper.getTypeFactory().constructParametricType(PageResponse.class, EmployeeResponse.class));

        assertThat(body.content()).isNotEmpty();
        assertThat(body.content().get(0).firstName()).isEqualTo("Marcus");
    }

    @Test
    @Order(12)
    @DisplayName("12. Employee Metadata - GET /api/employees/metadata")
    void testGetEmployeeMetadata() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(baseUrl() + "/api/employees/metadata"))
            .GET()
            .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);

        EmployeeMetadataResponse body = objectMapper.readValue(response.body(), EmployeeMetadataResponse.class);
        assertThat(body.departments()).isNotEmpty();
        assertThat(body.currencies()).isNotEmpty();
        assertThat(body.totalHeadcount()).isGreaterThanOrEqualTo(1);
    }

    @Test
    @Order(13)
    @DisplayName("13. Compensation Summary - GET /api/analytics/compensation-summary")
    void testGetCompensationSummary() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(baseUrl() + "/api/analytics/compensation-summary?targetCurrency=USD"))
            .GET()
            .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);

        CompensationSummaryResponse body = objectMapper.readValue(response.body(), CompensationSummaryResponse.class);
        assertThat(body.targetCurrency()).isEqualTo("USD");
        assertThat(body.metrics()).isNotNull();
    }

    @Test
    @Order(14)
    @DisplayName("14. Outlier Detection - GET /api/analytics/outliers")
    void testGetOutliers() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(baseUrl() + "/api/analytics/outliers?method=IQR&threshold=1.5&targetCurrency=USD"))
            .GET()
            .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);

        OutlierReportResponse body = objectMapper.readValue(response.body(), OutlierReportResponse.class);
        assertThat(body.detectionMethod()).isEqualTo("IQR");
    }

    @Test
    @Order(15)
    @DisplayName("15. Deactivate Employee - PATCH /api/employees/{id}/deactivate")
    void testDeactivateEmployee() throws Exception {
        assertThat(createdEmployeeId).isNotNull();

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(baseUrl() + "/api/employees/" + createdEmployeeId + "/deactivate"))
            .method("PATCH", HttpRequest.BodyPublishers.noBody())
            .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);

        EmployeeResponse body = objectMapper.readValue(response.body(), EmployeeResponse.class);
        assertThat(body.id()).isEqualTo(createdEmployeeId);
        assertThat(body.active()).isFalse();
    }

    @Test
    @Order(16)
    @DisplayName("16. Soft Delete Employee - DELETE /api/employees/{id} (204 No Content)")
    void testDeleteEmployee() throws Exception {
        assertThat(createdEmployeeId).isNotNull();

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(baseUrl() + "/api/employees/" + createdEmployeeId))
            .DELETE()
            .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(204);
    }
}
