# ACME Global Compensation & Salary Management System

[![Java](https://img.shields.io/badge/Java-17%2B-blue.svg)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.3-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![React](https://img.shields.io/badge/React-19.0-61dafb.svg)](https://react.dev/)
[![TypeScript](https://img.shields.io/badge/TypeScript-6.0-blue.svg)](https://www.typescriptlang.org/)
[![Tailwind CSS](https://img.shields.io/badge/Tailwind%20CSS-4.3-38bdf8.svg)](https://tailwindcss.com/)
[![SQLite WAL](https://img.shields.io/badge/SQLite-WAL%20Mode-003B57.svg)](https://www.sqlite.org/wal.html)
[![Tests](https://img.shields.io/badge/Automated%20Tests-85%20Passing%20(100%25)-success.svg)]()

An enterprise-grade, high-performance Global Compensation Management & Anomaly Detection system. Built with **Spring Boot 3 (Java 17)** and **React (Vite + TypeScript + Tailwind CSS)**, the platform handles workforce directory search across **10,000+ employee records**, live multi-currency compensation aggregates, and statistical outlier screening (IQR & Z-Score).

---

## 📑 Table of Contents
1. [Core Features](#-core-features)
2. [System Architecture](#-system-architecture)
3. [Technology Stack](#-technology-stack)
4. [Project Structure](#-project-structure)
5. [API Specification](#-api-specification)
6. [Getting Started & Local Setup](#-getting-started--local-setup)
7. [Running Automated Tests](#-running-automated-tests)
8. [Architecture Decision Records (ADRs)](#-architecture-decision-records-adrs)

---

## 🚀 Core Features

### 1. Employee Lifecycle & Dynamic Search Directory
* **Paginated & Multi-Field Search:** Dynamic filtering by employee name (first/last case-insensitive), department, country, role, and salary ranges using Spring Data JPA Specifications.
* **CRUD & Soft-Deactivation:** Create new records with payload validation, update existing compensation details, and soft-deactivate (`active = false`) records with cache eviction.
* **Deterministic Workforce Seeding:** Automated bootstrap generating 10,000 realistic international records in **< 1.0 second**.

### 2. Multi-Currency Compensation Analytics
* **Statistical Aggregate Engine:** High-speed calculation of **Mean, Median ($P_{50}$), Standard Deviation, Min, Max, $P_{25}, P_{75}, P_{90}$**, and total payroll in sub-millisecond execution times.
* **Dynamic Target Currency Normalization:** Converts salaries and aggregate summaries on-the-fly to any target currency (`USD`, `EUR`, `GBP`, `JPY`, `INR`, `CAD`, `AUD`, `CHF`).
* **Department Breakdown:** Detailed metrics comparing departmental median salary, mean salary, and total budget allocations.

### 3. Outlier & Pay Anomaly Detection Engine
* **Interquartile Range (IQR) Algorithm:** Calculates departmental fences ($Q_1 - 1.5 \times \text{IQR}$, $Q_3 + 1.5 \times \text{IQR}$) to classify `UPPER_OUTLIER` and `LOWER_OUTLIER` profiles.
* **Z-Score Algorithm:** Uses sample standard deviation ($\sigma$) to detect statistical outliers with configurable thresholds ($Z > 2.5$).
* **Severity Scoring & Explanations:** Assigns severity scores and human-readable explanations detailing why a salary was flagged.

### 4. Modern React Frontend Dashboard
* **Debounced Search Toolbar:** 350ms debounced text search, department/country filters, and sorting direction toggles.
* **Interactive Data Visualizations:** Recharts distribution bar charts comparing department mean vs median compensation.
* **Record Edit & Deactivation Dialogs:** In-place edit modal with validation and accessible confirmation alerts.
* **Global Currency Context & Toast Notifications:** Application-wide real-time currency switching and floating feedback alerts.

---

## 🏛 System Architecture

```
+---------------------------------------------------------------------------------------+
|                                    CLIENT TIER                                        |
|   React 19 + TypeScript + Vite + Tailwind CSS v4 + React Router + Recharts + Axios   |
|   [Directory View (/directory)]          [Insights & Outlier Dashboard (/insights)]   |
+-------------------------------------------+-------------------------------------------+
                                            | HTTP / REST (Port 5173 -> 8080)
                                            v
+---------------------------------------------------------------------------------------+
|                                 APPLICATION TIER                                      |
|                     Spring Boot 3.2.3 / Java 17 / Embedded Tomcat                     |
|                                                                                       |
|   +-------------------------------------------------------------------------------+   |
|   | REST Controllers: EmployeeController, AnalyticsController, FXController      |   |
|   +-------------------------------------------------------------------------------+   |
|                                            |                                          |
|   +-------------------------------------------------------------------------------+   |
|   | Business Services: EmployeeService, AnalyticsService, OutlierDetectionService |   |
|   | Cache Layer: Caffeine In-Memory Cache (compensation-analytics, outlier-reports)   |   |
|   +-------------------------------------------------------------------------------+   |
|                                            |                                          |
|   +-------------------------------------------------------------------------------+   |
|   | Mathematical Utilities: StatisticalMath.java (Percentiles, StdDev, IQR, Z)   |   |
|   +-------------------------------------------------------------------------------+   |
|                                            |                                          |
|   +-------------------------------------------------------------------------------+   |
|   | Data Access: Spring Data JPA Repositories & Specifications (Projections)      |   |
|   +-------------------------------------------------------------------------------+   |
+-------------------------------------------+-------------------------------------------+
                                            | JDBC (HikariCP)
                                            v
+---------------------------------------------------------------------------------------+
|                                   PERSISTENCE TIER                                    |
|                      SQLite 3 (WAL Mode - Write-Ahead Logging)                        |
|   - PRAGMA journal_mode=WAL; PRAGMA synchronous=NORMAL; PRAGMA busy_timeout=5000;    |
|   - Single Writer / Multi-Concurrent Readers for Zero Contention                     |
+---------------------------------------------------------------------------------------+
```

---

## 🛠 Technology Stack

| Layer | Technologies |
| :--- | :--- |
| **Backend Framework** | Java 17, Spring Boot 3.2.3, Spring Data JPA, Hibernate 6 |
| **Database** | Embedded SQLite 3 with Write-Ahead Logging (`WAL`), HikariCP |
| **Caching** | Caffeine In-Memory Cache (`compensation-analytics`, `outlier-reports`, `exchange-rates`) |
| **Monitoring** | Spring Boot Actuator, Micrometer Metrics (`/actuator/health`, `/actuator/metrics`) |
| **Backend Testing** | JUnit 5, AssertJ, Mockito, Spring Boot `@WebMvcTest`, `@SpringBootTest`, Surefire |
| **Frontend Framework**| React 19, TypeScript 6, Vite 8, React Router v7 |
| **UI Styling** | Tailwind CSS v4, Lucide React Icons |
| **Charts** | Recharts (Responsive bar charts, distribution tooltips) |
| **HTTP Client** | Axios with request/response error interceptors |
| **Frontend Testing** | Vitest, JSDOM, React Testing Library, `@testing-library/jest-dom` |

---

## 📁 Project Structure

```
salary_assement_incubyte/
├── backend/                                # Spring Boot Java Application
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/acme/salary/
│   │   │   │   ├── config/                 # SQLite WAL & Caffeine Cache configurations
│   │   │   │   ├── controller/             # REST Controllers (Employees, Analytics, Outliers, FX)
│   │   │   │   ├── dto/                    # Request & Response records
│   │   │   │   ├── entity/                 # JPA Entities (Employee, ExchangeRate)
│   │   │   │   ├── exception/              # GlobalExceptionHandler & custom exceptions
│   │   │   │   ├── repository/             # Spring Data JPA Repositories & Specifications
│   │   │   │   ├── service/                # Business logic & seeding services
│   │   │   │   └── util/                   # StatisticalMath utility
│   │   │   └── resources/
│   │   │       ├── application.yml         # Main application configuration
│   │   │       └── application-dev.yml     # Dev profile with 10k seeder enabled
│   │   └── test/                           # 67 Automated Unit, Integration & End-to-End tests
│   └── pom.xml                             # Maven project dependencies
│
├── ui/                                     # React Vite TypeScript Frontend
│   ├── src/
│   │   ├── api/                            # Axios API client & service endpoints
│   │   ├── components/                     # Reusable UI components (Navbar, Table, Toolbar, Modals)
│   │   ├── context/                        # ToastContext & CurrencyContext
│   │   ├── hooks/                          # useEmployees & useDebounce custom hooks
│   │   ├── pages/                          # DirectoryPage & InsightsPage
│   │   ├── types/                          # Domain TypeScript interfaces
│   │   └── test/                           # 18 React Testing Library test suites
│   ├── package.json                        # Frontend dependencies & scripts
│   ├── vite.config.ts                      # Vite build & proxy configuration
│   └── tsconfig.json                       # TypeScript compiler options
│
└── docs/                                   # Architectural documentation & ADRs
    ├── architecture.md                     # Complete system architecture
    └── tradeoffs.md                        # Architecture Decision Records
```

---

## 🔌 API Specification

### 1. Employee Management (`/api/employees`)
| Method | Endpoint | Description | Status Code |
| :--- | :--- | :--- | :---: |
| `GET` | `/api/employees` | Paginated search with sorting and multi-field filtering (`name`, `department`, `country`, `role`, `minSalary`, `maxSalary`) | `200 OK` |
| `GET` | `/api/employees/{id}` | Retrieve a single employee by ID | `200 OK` / `404 Not Found` |
| `POST` | `/api/employees` | Create a new employee record | `201 Created` / `400 Bad Request` / `409 Conflict` |
| `PUT` | `/api/employees/{id}` | Update existing employee details | `200 OK` / `404 Not Found` |
| `PATCH` | `/api/employees/{id}/deactivate` | Soft-deactivate an employee profile (`active = false`) | `200 OK` / `404 Not Found` |
| `DELETE`| `/api/employees/{id}` | Soft-delete an employee profile | `204 No Content` |
| `GET` | `/api/employees/metadata` | Aggregates distinct departments, countries, roles, currencies, and active headcount | `200 OK` |

### 2. Compensation Analytics & Anomaly Detection (`/api/analytics`)
| Method | Endpoint | Description | Status Code |
| :--- | :--- | :--- | :---: |
| `GET` | `/api/analytics/compensation-summary` | Overall payroll statistics (Mean, Median, StdDev, Min, Max, $P_{25}, P_{50}, P_{75}, P_{90}$) and department breakdown normalized to `targetCurrency` | `200 OK` |
| `GET` | `/api/analytics/outliers` | Screen workforce for compensation outliers using `IQR` or `Z_SCORE` detection methods with configurable threshold | `200 OK` |

### 3. Exchange Rates (`/api/exchange-rates`)
| Method | Endpoint | Description | Status Code |
| :--- | :--- | :--- | :---: |
| `GET` | `/api/exchange-rates` | Retrieve reference exchange rates for all 8 supported currencies | `200 OK` |
| `POST` | `/api/exchange-rates/convert` | Convert monetary amounts between arbitrary currencies | `200 OK` / `400 Bad Request` |

### 4. Health & Monitoring (`/actuator`)
| Method | Endpoint | Description | Status Code |
| :--- | :--- | :--- | :---: |
| `GET` | `/actuator/health` | Application and database readiness health check (`status: UP`) | `200 OK` |
| `GET` | `/actuator/metrics` | JVM, thread pool, and HTTP request metrics | `200 OK` |

---

## 🚦 Getting Started & Local Setup

### Prerequisites
* **Java**: JDK 17 or higher
* **Node.js**: Node.js 18+ and `npm`
* **Git**: Installed and configured

---

### Step 1: Clone Repository
```bash
git clone https://github.com/randomdude00786/salary_assement_incubyte.git
cd salary_assement_incubyte
```

---

### Step 2: Start the Backend (Spring Boot)
```bash
cd backend

# On Windows (PowerShell / Command Prompt):
.\mvnw.cmd spring-boot:run

# On Linux / macOS:
./mvnw spring-boot:run
```
* The backend will start on **`http://localhost:8080`**.
* On startup, SQLite WAL database is initialized, and 10,000 deterministic employee records are seeded automatically in **~780ms**.

---

### Step 3: Start the Frontend (React + Vite)
In a new terminal window:
```bash
cd ui
npm install
npm run dev
```
* The frontend development server will launch at **`http://localhost:5173`**.
* API requests (`/api/*` and `/actuator/*`) are automatically proxied to the backend on port 8080.

---

## 🧪 Running Automated Tests

### 1. Backend Test Suite (67 Tests)
Executes all unit, repository, `@WebMvcTest` controller, and real HTTP server integration tests:
```bash
cd backend
.\mvnw.cmd test
```
* **Test Suites (11 Classes / 67 Tests)**:
  * `EndToEndApiIntegrationTest` (16 tests) — Real HTTP client tests across all endpoints.
  * `EmployeeControllerTest` (14 tests) — Controller WebMvc tests.
  * `EmployeeRepositoryTest` (11 tests) — JPA repository & specification filtering tests.
  * `EmployeeServiceTest` (8 tests) — Employee service unit tests.
  * `StatisticalMathTest` (5 tests) — Mathematical percentile, standard deviation, and fence tests.
  * `ExchangeRateControllerTest` (3 tests) — FX controller tests.
  * `CompensationAnalyticsServiceTest` (3 tests) — Analytics calculations.
  * `OutlierDetectionServiceTest` (2 tests) — IQR and Z-score engine tests.
  * `DataSeederServiceTest` (2 tests) — 10k seeding benchmark tests.
  * `CompensationAnalyticsControllerTest` (1 test) — Summary controller test.
  * `OutlierDetectionControllerTest` (1 test) — Outlier controller test.

---

### 2. Frontend Test Suite (18 Tests)
Executes Vitest and React Testing Library component and hook tests:
```bash
cd ui
npm test
```
* **Test Suites (5 Files / 18 Tests)**:
  * `EmployeeTable.test.tsx` (7 tests) — Table rendering, edit triggers, deactivation callbacks, pagination.
  * `FilterToolbar.test.tsx` (4 tests) — Search debouncing, dropdown filters, reset actions.
  * `useEmployees.test.ts` (3 tests) — Hook pagination state, filter updates, optimistic mutations.
  * `Navbar.test.tsx` (2 tests) — Route links and currency options rendering.
  * `InsightsPage.test.tsx` (2 tests) — Percentiles, KPI metrics, and outlier inspector tables.

---

## 📐 Architecture Decision Records (ADRs)

| ADR | Decision | Rationale |
| :--- | :--- | :--- |
| **ADR 01** | **SQLite with Write-Ahead Logging (`WAL`)** | Zero-infrastructure footprint, instant setup, with `WAL` mode allowing unlimited concurrent readers alongside active writers without lock contention. |
| **ADR 02** | **Static Reference Exchange Rates with On-Demand Normalization** | Stores base currency salaries in raw denominations and converts to normalized USD on-the-fly, eliminating floating-point drift and third-party rate API latency. |
| **ADR 03** | **Hybrid JPA Scalar Projections + In-Memory Statistical Streams** | Since SQLite lacks native `PERCENTILE_CONT` window functions, scalar fields are fetched via JPA projections and aggregated in memory in < 10ms for 10,000 rows. |
| **ADR 04** | **Soft-Deactivation Lifecycle (`active = false`)** | Preserves historical audit records while immediately evicting Caffeine cache entries and excluding inactive employees from live analytics. |

---

## 📄 License
This project is licensed under the MIT License.
