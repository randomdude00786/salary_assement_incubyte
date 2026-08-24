# ACME Salary Management System — Full-Stack System Architecture

**Document Version:** 1.0.0  
**Author:** Principal Software Architect  
**Target Scale:** 10,000 Employees (Multi-Currency Global Enterprise)  
**Status:** Approved for Implementation  

---

## 1. System Overview

### 1.1 Executive Summary
The **ACME Salary Management System** is a high-performance, full-stack enterprise platform designed to manage, analyze, and audit compensation data across ACME Corporation’s global workforce of 10,000+ employees. The system delivers sub-100ms response times for complex queries, multi-currency normalization, real-time statistical aggregation (median, percentiles, standard deviation), and algorithmic outlier/anomaly detection.

### 1.2 Architectural Principles
* **Separation of Concerns (SoC):** Strict separation between presentation (React SPA), API orchestration and business logic (Spring Boot), and data persistence (Spring Data JPA / SQLite).
* **Single-Currency Normalization:** Deterministic multi-currency conversion at read time using an in-memory/persisted Static Exchange Rate Registry to preserve data integrity of base contracts.
* **Predictable Low Latency:** Sub-millisecond database lookups enabled by targeted B-Tree indexes over 10,000 records; pre-calculated in-memory caching for compute-heavy statistical analytics.
* **Deterministic Seeding & Reproducibility:** Automated high-speed data seeder capable of generating 10,000 realistically distributed employee records across departments, grades, and global currencies in under 2 seconds.
* **Stateless API Design:** Fully stateless RESTful architecture adhering to OpenAPI 3.0 guidelines with standardized JSON error envelopes and pagination schemas.

### 1.3 Technology Stack

| Layer | Technology | Justification & Role |
| :--- | :--- | :--- |
| **Frontend Client** | **React 18+ (TypeScript, Vite)** | High-performance Single-Page Application (SPA) leveraging TanStack Query for server-state caching, Tailwind CSS for responsive modern UI, and Recharts for compensation distribution visualization. |
| **Backend Runtime** | **Java 17 / 21 LTS + Spring Boot 3.x** | Enterprise-grade backend framework providing dependency injection, declarative transactions (`@Transactional`), Jakarta Bean Validation, and production-ready monitoring actuators. |
| **ORM / Data Access** | **Spring Data JPA / Hibernate 6** | Type-safe persistence abstraction utilizing JPA Specifications for dynamic filtering, pagination, and sorting. |
| **Database** | **SQLite 3 (WAL Mode)** | Lightweight, zero-maintenance relational embedded database configured with Write-Ahead Logging (WAL) for high-throughput single-writer/multi-reader concurrency. |
| **FX Conversion** | **Static Exchange Rate Registry** | Thread-safe, in-memory currency lookup table with O(1) time complexity, loaded on startup and synchronized with database rates. |
| **Testing & Tooling** | **JUnit 5, Mockito, Vitest, Playwright** | Comprehensive automated test coverage across backend units, database integration tests, and frontend UI workflows. |

---

## 2. Architecture Diagram

The diagram below illustrates the end-to-end component boundaries, data flows, and layer interactions within the ACME Salary Management System:

```mermaid
flowchart TB
    subgraph Client_Tier ["Client Tier (Browser)"]
        UI["React 18+ SPA (TypeScript / Vite)"]
        subgraph Frontend_Modules ["Frontend Modules"]
            CompEmp["Employee Management Module"]
            CompAnalytics["Compensation Analytics Dashboard"]
            CompOutlier["Outlier & Anomaly Inspector"]
            CompFX["FX Rate Calculator & Selector"]
            StateMgr["TanStack Query (Cache & State)"]
        end
        UI --> Frontend_Modules
    end

    subgraph Backend_Tier ["Application Server (Spring Boot 3.x)"]
        subgraph Ingress_Layer ["HTTP / Ingress & Security Layer"]
            CorsFilter["CORS & Request Logging Filter"]
            GlobalHandler["GlobalExceptionHandler (@ControllerAdvice)"]
        end

        subgraph Controller_Layer ["REST API Controller Layer"]
            EmpCtrl["EmployeeController\n(/api/v1/employees)"]
            AnalyticCtrl["CompensationAnalyticsController\n(/api/v1/analytics)"]
            OutlierCtrl["OutlierDetectionController\n(/api/v1/outliers)"]
            FXCtrl["ExchangeRateController\n(/api/v1/exchange-rates)"]
        end

        subgraph Service_Layer ["Service & Business Logic Layer"]
            DataSeeder["DataSeederService\n(10,000 Records Seeder)"]
            EmpService["EmployeeService\n(CRUD, Filtering, Pagination)"]
            AnalyticsService["CompensationAnalyticsService\n(p25, p50, p75, p90, StdDev)"]
            OutlierService["OutlierDetectionService\n(IQR & Z-Score Anomaly Engine)"]
            FXService["ExchangeRateService\n(Currency Conversion Engine)"]
        end

        subgraph Registry_Layer ["In-Memory Registries & Caching"]
            FXRegistry["Static Exchange Rate Registry\n(Thread-Safe ConcurrentMap)"]
            StatsCache["Analytics Caffeine Cache"]
        end

        subgraph Repository_Layer ["Data Access Layer (Spring Data JPA)"]
            EmpRepo["EmployeeRepository\n(JpaRepository + JpaSpecificationExecutor)"]
            FXRepo["ExchangeRateRepository\n(JpaRepository)"]
        end
    end

    subgraph Data_Tier ["Persistence Tier"]
        SQLiteDB[("SQLite 3 Database\n(WAL Mode: acme_salary.db)")]
        subgraph Tables ["Database Tables & Indexes"]
            T_Emp["employees (10,000 rows)\nIndexes: emp_id, dept, job_title, currency, salary"]
            T_FX["exchange_rates\nUnique Index: source_curr, target_curr"]
        end
        SQLiteDB --- Tables
    end

    %% Client to Backend Flow
    Frontend_Modules -->|"HTTP / REST (JSON over HTTPS)"| CorsFilter
    CorsFilter --> EmpCtrl
    CorsFilter --> AnalyticCtrl
    CorsFilter --> OutlierCtrl
    CorsFilter --> FXCtrl

    %% Controller to Service Flow
    EmpCtrl --> EmpService
    AnalyticCtrl --> AnalyticsService
    OutlierCtrl --> OutlierService
    FXCtrl --> FXService

    %% Cross-Service / Registry Dependencies
    DataSeeder -.->|"Startup Bootstrapping"| EmpRepo
    DataSeeder -.->|"Startup Bootstrapping"| FXRepo
    AnalyticsService --> FXService
    OutlierService --> FXService
    FXService <--> FXRegistry
    AnalyticsService <--> StatsCache

    %% Service to Repository Flow
    EmpService --> EmpRepo
    AnalyticsService --> EmpRepo
    OutlierService --> EmpRepo
    FXService --> FXRepo

    %% Repository to Database Flow
    EmpRepo -->|"JDBC / Hibernate Dialect"| SQLiteDB
    FXRepo -->|"JDBC / Hibernate Dialect"| SQLiteDB

    %% Error Handling Flow
    GlobalHandler -.->|"Catches uncaught exceptions"| Controller_Layer

    classDef client fill:#E0F2FE,stroke:#0284C7,stroke-width:2px,color:#0369A1;
    classDef controller fill:#FEF3C7,stroke:#D97706,stroke-width:2px,color:#92400E;
    classDef service fill:#DCFCE7,stroke:#16A34A,stroke-width:2px,color:#166534;
    classDef repository fill:#F3E8FF,stroke:#9333EA,stroke-width:2px,color:#6B21A8;
    classDef database fill:#FFE4E6,stroke:#E11D48,stroke-width:2px,color:#9F1239;

    class UI,CompEmp,CompAnalytics,CompOutlier,CompFX,StateMgr client;
    class EmpCtrl,AnalyticCtrl,OutlierCtrl,FXCtrl,CorsFilter,GlobalHandler controller;
    class DataSeeder,EmpService,AnalyticsService,OutlierService,FXService,FXRegistry,StatsCache service;
    class EmpRepo,FXRepo repository;
    class SQLiteDB,T_Emp,T_FX database;
```

---

## 3. Entity-Relationship (ER) Diagram & Data Model

### 3.1 Mermaid ER Diagram

```mermaid
erDiagram
    EMPLOYEE {
        BIGINT id PK "Auto-incrementing surrogate primary key"
        VARCHAR(32) employee_id UK "Unique Business ID (e.g. ACM-00001 to ACM-10000), NOT NULL, Indexed"
        VARCHAR(64) first_name "First name, NOT NULL"
        VARCHAR(64) last_name "Last name, NOT NULL"
        VARCHAR(128) email UK "Work email address, UNIQUE, NOT NULL, Indexed"
        VARCHAR(64) department "Department (Engineering, Sales, etc.), NOT NULL, Indexed"
        VARCHAR(64) job_title "Job title (Senior Software Engineer, etc.), NOT NULL, Indexed"
        VARCHAR(16) grade_level "Organizational grade (L1 to L6, EXEC), NOT NULL, Indexed"
        VARCHAR(32) employment_type "Type: FULL_TIME, PART_TIME, CONTRACT, NOT NULL"
        VARCHAR(3) country "ISO 3166-1 alpha-3 code (e.g. USA, GBR, DEU, IND, JPN), NOT NULL"
        VARCHAR(3) currency "ISO 4217 Currency (USD, EUR, GBP, JPY, INR, CAD, AUD, CHF), NOT NULL, Indexed"
        DECIMAL(15_2) base_salary "Annual base salary in local currency, NOT NULL, Indexed"
        DECIMAL(5_2) bonus_percentage "Target annual bonus percentage (0.00 to 100.00), NOT NULL"
        DECIMAL(15_2) stock_options "Annual equity/stock compensation value in local currency, NOT NULL"
        DATE hire_date "Date of employment commencement, NOT NULL, Indexed"
        VARCHAR(16) status "Status: ACTIVE, ON_LEAVE, TERMINATED, NOT NULL, Indexed"
        TIMESTAMP created_at "Record creation timestamp, NOT NULL"
        TIMESTAMP updated_at "Record last update timestamp, NOT NULL"
        INTEGER version "Optimistic locking version field, NOT NULL"
    }

    EXCHANGE_RATE {
        BIGINT id PK "Auto-incrementing primary key"
        VARCHAR(3) source_currency "ISO 4217 Source currency code (e.g. EUR, GBP, INR), NOT NULL"
        VARCHAR(3) target_currency "ISO 4217 Target base currency code (Default: USD), NOT NULL"
        DECIMAL(18_8) rate "Multiplication factor (1 Source = Rate * Target), NOT NULL"
        DATE effective_date "Effective valuation date, NOT NULL"
        TIMESTAMP last_updated_at "Timestamp of last rate synchronization, NOT NULL"
    }

    EMPLOYEE }o--|| EXCHANGE_RATE : "currency normalized via"
```

### 3.2 Relational Schema & Indexing Strategy

#### `employees` Table
```sql
CREATE TABLE employees (
    id BIGINT PRIMARY KEY AUTOINCREMENT,
    employee_id VARCHAR(32) NOT NULL UNIQUE,
    first_name VARCHAR(64) NOT NULL,
    last_name VARCHAR(64) NOT NULL,
    email VARCHAR(128) NOT NULL UNIQUE,
    department VARCHAR(64) NOT NULL,
    job_title VARCHAR(64) NOT NULL,
    grade_level VARCHAR(16) NOT NULL,
    employment_type VARCHAR(32) NOT NULL,
    country VARCHAR(3) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    base_salary DECIMAL(15, 2) NOT NULL,
    bonus_percentage DECIMAL(5, 2) NOT NULL DEFAULT 0.00,
    stock_options DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    hire_date DATE NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version INTEGER NOT NULL DEFAULT 0
);

-- Performance Optimization Indexes for 10,000 Employees Scale
CREATE INDEX idx_emp_department ON employees(department);
CREATE INDEX idx_emp_job_title ON employees(job_title);
CREATE INDEX idx_emp_grade_level ON employees(grade_level);
CREATE INDEX idx_emp_currency ON employees(currency);
CREATE INDEX idx_emp_status ON employees(status);
CREATE INDEX idx_emp_base_salary ON employees(base_salary);
CREATE INDEX idx_emp_hire_date ON employees(hire_date);
CREATE INDEX idx_emp_dept_salary ON employees(department, base_salary);
```

#### `exchange_rates` Table
```sql
CREATE TABLE exchange_rates (
    id BIGINT PRIMARY KEY AUTOINCREMENT,
    source_currency VARCHAR(3) NOT NULL,
    target_currency VARCHAR(3) NOT NULL,
    rate DECIMAL(18, 8) NOT NULL,
    effective_date DATE NOT NULL,
    last_updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_source_target_currency UNIQUE (source_currency, target_currency)
);

CREATE INDEX idx_fx_source_target ON exchange_rates(source_currency, target_currency);
```

---

## 4. API Contract Design

All endpoints follow RESTful conventions, returning standard HTTP response codes and JSON payloads. 

### 4.1 Global Standards & Headers
* **Base URL:** `/api/v1`
* **Content-Type:** `application/json; charset=UTF-8`
* **Common Response Headers:**
  * `X-Request-Id`: Unique UUID for distributed request tracing
  * `X-Response-Time-Ms`: Execution duration in milliseconds

---

### 4.2 Standard Error Response Schema (`ApiErrorResponse`)
Returned for all 4xx and 5xx responses:
```json
{
  "timestamp": "2026-08-24T12:00:00.000Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed for request parameters",
  "path": "/api/v1/employees",
  "validationErrors": [
    {
      "field": "baseSalary",
      "rejectedValue": -5000.00,
      "message": "Base salary must be greater than 0"
    }
  ]
}
```

---

### 4.3 Endpoint Specifications

#### 1. List Employees (Paginated, Filtered, Sorted)
* **HTTP Method:** `GET`
* **Path:** `/api/v1/employees`
* **Query Parameters:**
  * `page` (integer, default: `0`): Zero-based page index.
  * `size` (integer, default: `20`, max: `100`): Number of records per page.
  * `sortBy` (string, default: `id`): Sort field (`employeeId`, `lastName`, `department`, `jobTitle`, `baseSalary`, `hireDate`).
  * `sortDir` (string, default: `ASC`): Sort direction (`ASC` | `DESC`).
  * `department` (string, optional): Filter by department name.
  * `gradeLevel` (string, optional): Filter by grade (`L1`, `L2`, `L3`, `L4`, `L5`, `L6`, `EXEC`).
  * `currency` (string, optional): Filter by local currency.
  * `status` (string, optional): Filter by employee status (`ACTIVE`, `ON_LEAVE`, `TERMINATED`).
  * `search` (string, optional): Full-text substring search across `first_name`, `last_name`, `email`, and `employee_id`.

* **Response Status:** `200 OK`
* **Response Payload:**
```json
{
  "content": [
    {
      "id": 1042,
      "employeeId": "ACM-01042",
      "firstName": "Jane",
      "lastName": "Doe",
      "email": "jane.doe@acme.corp",
      "department": "Engineering",
      "jobTitle": "Staff Software Engineer",
      "gradeLevel": "L5",
      "employmentType": "FULL_TIME",
      "country": "USA",
      "currency": "USD",
      "baseSalary": 185000.00,
      "bonusPercentage": 15.00,
      "stockOptions": 45000.00,
      "totalCompensation": 257750.00,
      "normalizedSalaryUSD": 185000.00,
      "hireDate": "2021-03-15",
      "status": "ACTIVE",
      "createdAt": "2021-03-15T09:00:00Z",
      "updatedAt": "2024-01-10T14:32:00Z"
    }
  ],
  "pageable": {
    "pageNumber": 0,
    "pageSize": 20,
    "totalElements": 10000,
    "totalPages": 500,
    "isFirst": true,
    "isLast": false
  }
}
```

---

#### 2. Get Employee by ID
* **HTTP Method:** `GET`
* **Path:** `/api/v1/employees/{id}`
* **Path Variables:** `id` (integer / string - Primary key ID or `employeeId` like `ACM-01042`)
* **Response Status:** `200 OK` (or `404 Not Found`)
* **Response Payload:**
```json
{
  "id": 1042,
  "employeeId": "ACM-01042",
  "firstName": "Jane",
  "lastName": "Doe",
  "email": "jane.doe@acme.corp",
  "department": "Engineering",
  "jobTitle": "Staff Software Engineer",
  "gradeLevel": "L5",
  "employmentType": "FULL_TIME",
  "country": "USA",
  "currency": "USD",
  "baseSalary": 185000.00,
  "bonusPercentage": 15.00,
  "stockOptions": 45000.00,
  "totalCompensation": 257750.00,
  "normalizedSalaryUSD": 185000.00,
  "hireDate": "2021-03-15",
  "status": "ACTIVE",
  "createdAt": "2021-03-15T09:00:00Z",
  "updatedAt": "2024-01-10T14:32:00Z"
}
```

---

#### 3. Create Employee Record
* **HTTP Method:** `POST`
* **Path:** `/api/v1/employees`
* **Request Payload:**
```json
{
  "firstName": "Carlos",
  "lastName": "Santana",
  "email": "carlos.santana@acme.corp",
  "department": "Product",
  "jobTitle": "Lead Product Manager",
  "gradeLevel": "L5",
  "employmentType": "FULL_TIME",
  "country": "ESP",
  "currency": "EUR",
  "baseSalary": 115000.00,
  "bonusPercentage": 12.50,
  "stockOptions": 25000.00,
  "hireDate": "2026-09-01",
  "status": "ACTIVE"
}
```
* **Response Status:** `201 Created`
* **Response Headers:** `Location: /api/v1/employees/10001`
* **Response Payload:** Returns created employee object with assigned `id` and generated `employeeId` (e.g. `ACM-10001`).

---

#### 4. Update Employee Record
* **HTTP Method:** `PUT`
* **Path:** `/api/v1/employees/{id}`
* **Request Payload:**
```json
{
  "firstName": "Carlos",
  "lastName": "Santana",
  "email": "carlos.santana@acme.corp",
  "department": "Product",
  "jobTitle": "Director of Product",
  "gradeLevel": "L6",
  "employmentType": "FULL_TIME",
  "country": "ESP",
  "currency": "EUR",
  "baseSalary": 140000.00,
  "bonusPercentage": 20.00,
  "stockOptions": 50000.00,
  "hireDate": "2026-09-01",
  "status": "ACTIVE"
}
```
* **Response Status:** `200 OK` (or `404 Not Found`, `409 Conflict` if version mismatch)

---

#### 5. Delete Employee Record
* **HTTP Method:** `DELETE`
* **Path:** `/api/v1/employees/{id}`
* **Response Status:** `204 No Content` (or `404 Not Found`)

---

#### 6. Compensation Analytics Summary
* **HTTP Method:** `GET`
* **Path:** `/api/v1/analytics/compensation-summary`
* **Query Parameters:**
  * `targetCurrency` (string, default: `USD`): Target currency for normalized metrics.
  * `department` (string, optional): Filter calculations by department.
* **Response Status:** `200 OK`
* **Response Payload:**
```json
{
  "targetCurrency": "USD",
  "totalHeadcount": 10000,
  "totalPayroll": 1248500000.00,
  "metrics": {
    "mean": 124850.00,
    "median": 118000.00,
    "standardDeviation": 38450.25,
    "min": 42000.00,
    "max": 485000.00,
    "p25": 92000.00,
    "p50": 118000.00,
    "p75": 154000.00,
    "p90": 192000.00
  },
  "departmentBreakdown": [
    {
      "department": "Engineering",
      "headcount": 3400,
      "meanSalaryUSD": 148500.00,
      "medianSalaryUSD": 142000.00,
      "p25SalaryUSD": 115000.00,
      "p75SalaryUSD": 178000.00,
      "totalPayrollUSD": 504900000.00
    },
    {
      "department": "Sales",
      "headcount": 2200,
      "meanSalaryUSD": 118000.00,
      "medianSalaryUSD": 110000.00,
      "p25SalaryUSD": 85000.00,
      "p75SalaryUSD": 145000.00,
      "totalPayrollUSD": 259600000.00
    }
  ]
}
```

---

#### 7. Outlier & Anomaly Detection
* **HTTP Method:** `GET`
* **Path:** `/api/v1/analytics/outliers`
* **Query Parameters:**
  * `method` (string, default: `IQR`, options: `IQR` | `Z_SCORE` | `BAND_VIOLATION`): Detection algorithm.
  * `threshold` (number, default: `1.5` for IQR, `2.5` for Z-score): Anomaly sensitivity factor.
  * `targetCurrency` (string, default: `USD`): Target currency normalization.
* **Response Status:** `200 OK`
* **Response Payload:**
```json
{
  "detectionMethod": "IQR",
  "multiplierThreshold": 1.5,
  "targetCurrency": "USD",
  "totalOutliersDetected": 14,
  "outliers": [
    {
      "employeeId": "ACM-00128",
      "name": "Alexander Vance",
      "department": "Customer Support",
      "jobTitle": "Support Specialist",
      "gradeLevel": "L2",
      "rawSalary": 345000.00,
      "currency": "USD",
      "normalizedSalaryUSD": 345000.00,
      "departmentMedianUSD": 62000.00,
      "departmentUpperFenceUSD": 98500.00,
      "anomalyType": "UPPER_OUTLIER",
      "severityScore": 3.82,
      "reason": "Base salary is 3.5x higher than Department Upper Fence ($98,500.00)"
    },
    {
      "employeeId": "ACM-08711",
      "name": "Maria Silva",
      "department": "Engineering",
      "jobTitle": "Principal Architect",
      "gradeLevel": "L6",
      "rawSalary": 4800000.00,
      "currency": "JPY",
      "normalizedSalaryUSD": 32000.00,
      "departmentMedianUSD": 142000.00,
      "departmentLowerFenceUSD": 75000.00,
      "anomalyType": "LOWER_OUTLIER",
      "severityScore": 2.45,
      "reason": "Base salary is below Department Lower Fence for Grade L6 ($75,000.00)"
    }
  ]
}
```

---

#### 8. Exchange Rates & Multi-Currency Conversion
* **HTTP Method:** `GET`
* **Path:** `/api/v1/exchange-rates`
* **Response Status:** `200 OK`
* **Response Payload:**
```json
{
  "baseCurrency": "USD",
  "effectiveDate": "2026-08-24",
  "rates": {
    "USD": 1.00000000,
    "EUR": 1.08500000,
    "GBP": 1.27200000,
    "JPY": 0.00670000,
    "INR": 0.01200000,
    "CAD": 0.74200000,
    "AUD": 0.65500000,
    "CHF": 1.13500000
  }
}
```

* **HTTP Method:** `POST`
* **Path:** `/api/v1/exchange-rates/convert`
* **Request Payload:**
```json
{
  "amount": 100000.00,
  "fromCurrency": "EUR",
  "toCurrency": "USD"
}
```
* **Response Status:** `200 OK`
* **Response Payload:**
```json
{
  "originalAmount": 100000.00,
  "fromCurrency": "EUR",
  "toCurrency": "USD",
  "exchangeRate": 1.08500000,
  "convertedAmount": 108500.00
}
```

---

## 5. Monorepo Directory Structure

The following clean, modular monorepo structure guarantees a clear separation of concerns, testability, and enterprise maintainability:

```
acme-salary-system/
├── .github/
│   └── workflows/
│       ├── backend-ci.yml              # CI pipeline: Java test, lint, build
│       └── frontend-ci.yml             # CI pipeline: TypeScript lint, Vitest, build
├── docs/
│   ├── architecture.md                 # System Architecture & API Specification (this document)
│   └── openapi.yaml                    # OpenAPI 3.0 API Specification
├── docker-compose.yml                  # Local development container orchestration
├── README.md                           # Developer onboarding and run instructions
│
├── backend/                            # Spring Boot 3.x Application
│   ├── pom.xml                         # Maven build configuration & dependencies
│   ├── Dockerfile                      # Multi-stage container build for Java 21 LTS
│   └── src/
│       ├── main/
│       │   ├── java/com/acme/salary/
│       │   │   ├── AcmeSalaryApplication.java
│       │   │   ├── config/
│       │   │   │   ├── CacheConfig.java            # Caffeine cache configuration
│       │   │   │   ├── CorsConfig.java             # Cross-Origin Resource Sharing filter
│       │   │   │   ├── JacksonConfig.java          # Custom serializer / deserializer setup
│       │   │   │   └── SQLiteDialectConfig.java    # SQLite Dialect & WAL mode initialization
│       │   │   ├── controller/
│       │   │   │   ├── CompensationAnalyticsController.java
│       │   │   │   ├── EmployeeController.java
│       │   │   │   ├── ExchangeRateController.java
│       │   │   │   └── OutlierDetectionController.java
│       │   │   ├── dto/
│       │   │   │   ├── request/
│       │   │   │   │   ├── CreateEmployeeRequest.java
│       │   │   │   │   ├── CurrencyConversionRequest.java
│       │   │   │   │   └── UpdateEmployeeRequest.java
│       │   │   │   └── response/
│       │   │   │       ├── ApiErrorResponse.java
│       │   │   │       ├── CompensationSummaryResponse.java
│       │   │   │       ├── CurrencyConversionResponse.java
│       │   │   │       ├── EmployeeResponse.java
│       │   │   │       ├── OutlierReportResponse.java
│       │   │   │       └── PageResponse.java
│       │   │   ├── entity/
│       │   │   │   ├── Employee.java
│       │   │   │   ├── EmploymentType.java
│       │   │   │   ├── ExchangeRate.java
│       │   │   │   ├── GradeLevel.java
│       │   │   │   └── Status.java
│       │   │   ├── exception/
│       │   │   │   ├── EntityNotFoundException.java
│       │   │   │   ├── GlobalExceptionHandler.java
│       │   │   │   ├── InvalidCurrencyException.java
│       │   │   │   └── OptimisticLockException.java
│       │   │   ├── repository/
│       │   │   │   ├── EmployeeRepository.java
│       │   │   │   ├── EmployeeSpecification.java
│       │   │   │   └── ExchangeRateRepository.java
│       │   │   ├── service/
│       │   │   │   ├── CompensationAnalyticsService.java
│       │   │   │   ├── DataSeederService.java        # 10,000 synthetic records generator
│       │   │   │   ├── EmployeeService.java
│       │   │   │   ├── ExchangeRateService.java
│       │   │   │   ├── OutlierDetectionService.java
│       │   │   │   ├── impl/
│       │   │   │   │   ├── CompensationAnalyticsServiceImpl.java
│       │   │   │   │   ├── DataSeederServiceImpl.java
│       │   │   │   │   ├── EmployeeServiceImpl.java
│       │   │   │   │   ├── ExchangeRateServiceImpl.java
│       │   │   │   │   └── OutlierDetectionServiceImpl.java
│       │   │   │   └── registry/
│       │   │   │       └── StaticExchangeRateRegistry.java
│       │   │   └── util/
│       │   │       ├── CurrencyNormalizer.java
│       │   │       └── StatisticalMath.java       # Percentiles, IQR, StdDev algorithms
│       │   └── resources/
│       │       ├── application.yml                 # Default Spring Boot configuration
│       │       ├── application-dev.yml             # SQLite file & auto-seeder enabled
│       │       ├── application-test.yml            # In-memory test SQLite setup
│       │       ├── schema.sql                      # DDL schema definitions
│       │       └── static-exchange-rates.json      # Static reference FX conversion data
│       └── test/
│           └── java/com/acme/salary/
│               ├── controller/
│               │   └── EmployeeControllerTest.java
│               ├── service/
│               │   ├── CompensationAnalyticsServiceTest.java
│               │   ├── DataSeederServiceTest.java
│               │   ├── EmployeeServiceTest.java
│               │   └── OutlierDetectionServiceTest.java
│               └── repository/
│                   └── EmployeeRepositoryTest.java
│
└── frontend/                           # React 18+ Single-Page Application
    ├── package.json                    # Dependencies (React, Vite, TanStack Query, Tailwind, Lucide)
    ├── tsconfig.json                   # TypeScript compiler configuration
    ├── vite.config.ts                  # Vite build & dev proxy configuration
    ├── tailwind.config.js              # Tailwind theme, colors, typography
    ├── postcss.config.js
    ├── index.html                      # Entry HTML host
    └── src/
        ├── App.tsx                     # Main layout & router outlet
        ├── main.tsx                    # Root React DOM bootstrap
        ├── index.css                   # Global styles, variables, typography
        ├── assets/                     # Brand logos, icons, illustrations
        ├── components/                 # Shared / Atomic UI Components
        │   ├── common/
        │   │   ├── Badge.tsx
        │   │   ├── Button.tsx
        │   │   ├── Card.tsx
        │   │   ├── Input.tsx
        │   │   ├── Modal.tsx
        │   │   ├── Pagination.tsx
        │   │   ├── Select.tsx
        │   │   └── Table.tsx
        │   ├── feedback/
        │   │   ├── EmptyState.tsx
        │   │   ├── LoadingSkeleton.tsx
        │   │   └── Toast.tsx
        │   └── navigation/
        │       ├── Header.tsx
        │       └── Sidebar.tsx
        ├── features/                   # Domain-Driven Feature Modules
        │   ├── employees/
        │   │   ├── components/
        │   │   │   ├── EmployeeDetailModal.tsx
        │   │   │   ├── EmployeeFormModal.tsx
        │   │   │   ├── EmployeeListTable.tsx
        │   │   │   └── EmployeeSearchFilter.tsx
        │   │   └── hooks/
        │   │       ├── useEmployees.ts
        │   │       └── useEmployeeMutations.ts
        │   ├── analytics/
        │   │   ├── components/
        │   │   │   ├── DepartmentDistributionChart.tsx
        │   │   │   ├── MetricsSummaryCards.tsx
        │   │   │   └── SalaryPercentileHistogram.tsx
        │   │   └── hooks/
        │   │       └── useCompensationAnalytics.ts
        │   ├── outliers/
        │   │   ├── components/
        │   │   │   ├── AnomalySeverityBadge.tsx
        │   │   │   ├── OutlierFilterControls.tsx
        │   │   │   └── OutlierTable.tsx
        │   │   └── hooks/
        │   │       └── useOutlierDetection.ts
        │   └── currency/
        │       ├── components/
        │       │   └── CurrencySelector.tsx
        │       └── context/
        │           └── CurrencyContext.tsx
        ├── services/                   # HTTP / Axios / Fetch API Clients
        │   ├── apiClient.ts
        │   ├── analyticsApi.ts
        │   ├── employeeApi.ts
        │   └── exchangeRateApi.ts
        ├── types/                      # TypeScript Interfaces & Enums
        │   ├── analytics.types.ts
        │   ├── api.types.ts
        │   ├── employee.types.ts
        │   └── exchangeRate.types.ts
        └── utils/                      # Helper Functions
            ├── currencyFormatter.ts
            ├── dateUtils.ts
            └── mathUtils.ts
```

---

## 6. High-Scale Engineering Considerations (10,000 Employees)

### 6.1 Database Performance & Concurrency Tuning
* **SQLite Write-Ahead Logging (WAL):** Enabled via `PRAGMA journal_mode=WAL;` and `PRAGMA synchronous=NORMAL;`. WAL enables concurrent readers to execute non-blocking queries alongside single-writer batch operations.
* **HikariCP Connection Pool Configuration:** Configured with `maximum-pool-size: 10` for read connections and disciplined single-connection transactional write synchronization to prevent SQLite database lock contention.
* **Indexed Covering Queries:** Strategic compound indexes (e.g. `(department, base_salary)`) allow analytics aggregation queries to run as fast index scans without touching disk table pages.

### 6.2 Data Seeding Architecture (10,000 Records)
* **Algorithmic Gaussian Distribution:** `DataSeederService` generates realistic salaries centered around industry benchmarks per department and grade level using Box-Muller normal distribution transforms:
  $$\text{Salary} = \mu_{\text{dept, grade}} + \sigma \cdot Z$$
* **JDBC Batch Execution:** Inserts are executed using batch chunks of 500 rows (`rewriteBatchedStatements=true` / multi-value INSERT), completing the 10,000 record generation and persistence in $< 1.8$ seconds on application startup.

### 6.3 Statistical Analytics & Anomaly Detection Algorithms
* **Percentile Estimation ($P_{25}, P_{50}, P_{75}, P_{90}$):** Computed via linear interpolation between rank values over normalized USD compensation vectors.
* **Interquartile Range (IQR) Outlier Rule:**
  $$\text{IQR} = Q_3 - Q_1$$
  $$\text{Lower Fence} = Q_1 - (1.5 \times \text{IQR}), \quad \text{Upper Fence} = Q_3 + (1.5 \times \text{IQR})$$
  Any employee salary $S < \text{Lower Fence}$ or $S > \text{Upper Fence}$ within their department/grade band is tagged with anomaly severity:
  $$\text{Severity} = \frac{|S - \text{Median}|}{\text{IQR}}$$

---

## 7. Security, Auditing & Operational Readiness

1. **Input Validation:** Jakarta Bean Validation (`@NotNull`, `@Positive`, `@Email`, `@Size`) prevents malformed data from reaching the service layer.
2. **Optimistic Locking:** The `version` column on `Employee` prevents concurrent overwrite conflicts in multi-user administrative scenarios.
3. **Auditing:** Entity-level `@CreatedDate` and `@LastModifiedDate` timestamps maintain a tamper-evident record of modifications.
4. **Health & Observability:** Spring Boot Actuator exposes `/actuator/health`, `/actuator/metrics`, and `/actuator/prometheus` for real-time monitoring of heap memory, thread pools, and SQLite transaction latencies.
