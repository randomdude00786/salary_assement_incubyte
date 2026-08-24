# ACME Salary Management System — Architectural Decision Records (ADRs) & Tradeoffs

**Document Version:** 1.0.0  
**Author:** Lead Software Architect  
**Scope:** v1 Core Architecture & Production Strategy  
**Status:** Approved & Baselined  

---

## Executive Summary

This document establishes the **Architectural Decision Records (ADRs)** and technical tradeoff evaluations for the v1 implementation of the **ACME Salary Management System** (10,000 global employees). 

Architectural decisions in this system prioritize:
1. **Zero-friction deployment and minimal operational overhead** for localized evaluation and enterprise deployment.
2. **Deterministic, reproducible analytics** with zero external runtime network failure modes.
3. **Sub-second response times** across deep statistical aggregations (percentiles, median, interquartile range outlier detection).
4. **Data auditability and historical integrity** for global compensation compliance.

---

## ADR Index

| ADR ID | Decision Title | Status | Primary Driver |
| :--- | :--- | :--- | :--- |
| **ADR 01** | [Relational Database Selection: SQLite vs. PostgreSQL/MySQL](#adr-01-relational-database-selection-sqlite-vs-postgresql--mysql) | **Accepted** | Operational simplicity & zero-config local performance |
| **ADR 02** | [Exchange Rate Strategy: Static Seed Table vs. Live FX API](#adr-02-exchange-rate-strategy-static-seed-table-vs-live-fx-api) | **Accepted** | Determinism, reliability & zero external latency |
| **ADR 03** | [Aggregation Execution Layer: Hybrid SQL + In-Memory Java Streams](#adr-03-aggregation-execution-layer-database-sql-vs-in-memory-java-streams) | **Accepted** | Statistical flexibility & SQLite engine limitations |
| **ADR 04** | [Employee Lifecycle Strategy: Soft Delete / Deactivation vs. Hard Delete](#adr-04-employee-lifecycle-strategy-soft-delete--deactivation-vs-hard-delete) | **Accepted** | Audit compliance, analytics continuity & data safety |

---

## ADR 01: Relational Database Selection (SQLite vs. PostgreSQL / MySQL)

### Status
**Accepted**

### Context & Problem Statement
The ACME Salary Management System must persist and query 10,000 employee records with demographic, organizational, and multi-currency compensation attributes. The system requires relational query capabilities, ACID transaction compliance, indexing for fast filtering and pagination, and seamless local and containerized development without requiring complex infrastructure provisioning.

### Decision Drivers
* **Deployment Friction:** The application should run out-of-the-box in standalone environments and CI/CD pipelines without orchestrating external database containers.
* **Dataset Scale:** 10,000 records constitutes an in-process dataset size of approximately 5–15 MB of relational data, well within single-node memory and embedded storage capacities.
* **Read-to-Write Ratio:** Compensation systems exhibit a read-heavy profile (~95% read/analytics queries vs. ~5% batch seeding and record updates).
* **ACID Guarantees:** Strict transactional integrity for salary updates and employee profile modifications.

### Considered Options
1. **SQLite 3 with Write-Ahead Logging (WAL) Mode (Selected)**
2. **PostgreSQL 16 (Standalone or Containerized Instance)**
3. **MySQL 8.0 / MariaDB**
4. **In-Memory H2 Database**

### Decision Outcome
**Adopted SQLite 3 configured with Write-Ahead Logging (WAL) mode** as the primary relational database for the v1 release, managed via Spring Data JPA and Hibernate with custom dialect configurations.

```
+-------------------------------------------------------------+
|                     Application Server                      |
|  +---------------------+        +------------------------+  |
|  | Reader Thread Pool  |        |  Single Writer Thread  |  |
|  +----------+----------+        +-----------+------------+  |
|             | (Concurrent Reads)            | (Exclusive)   |
|             v                               v               |
|      +---------------+             +-----------------+      |
|      | Shared Memory |             | Write-Ahead Log |      |
|      |    (SHM)      |             |     (WAL)       |      |
|      +-------+-------+             +--------+--------+      |
|              |                              |               |
|              +--------------+---------------+               |
|                             v                               |
|              +-----------------------------+                |
|              |   acme_salary.db (Disk)     |                |
|              +-----------------------------+                |
+-------------------------------------------------------------+
```

### Tradeoffs & Consequences

#### Positive Consequences (Pros)
* **Zero Infrastructure Overhead:** Single embedded `.db` file eliminates external database servers, networking configurations, connection timeouts, and credential provisioning.
* **Blazing Local Read Throughput:** Direct memory-mapped disk I/O provides sub-millisecond query latencies for indexed lookups over 10,000 rows.
* **WAL Mode Concurrency:** Enabling `PRAGMA journal_mode=WAL;` and `PRAGMA synchronous=NORMAL;` allows multiple concurrent readers to query data simultaneously while write transactions commit without blocking readers.
* **Zero Cold-Start Latency:** Instantaneous boot times for integration testing and local developer workflows.

#### Negative Consequences & Mitigations (Cons)
* **Single-Writer Constraint:** SQLite serializes write transactions (one write transaction at a time).
  * *Mitigation:* HikariCP is configured with a strict transaction discipline, and write transactions are kept ultra-short ($< 5\text{ ms}$). For 10,000 employees with low write concurrency, write contention remains virtually non-existent.
* **Lack of Advanced Analytical Window/Aggregate SQL Functions:** SQLite lacks native functions for percentiles ($P_{50}, P_{75}, P_{90}$) and median calculations.
  * *Mitigation:* Addressed via ADR 03 (In-Memory Java Stream analytics engine).

### Re-evaluation Trigger for v2
* Workforce expands beyond $> 100,000$ employees.
* Requirement for multi-region active-active write nodes or horizontal backend scaling across multiple stateless container instances.

---

## ADR 02: Exchange Rate Strategy (Static Seed Table vs. Live FX API)

### Status
**Accepted**

### Context & Problem Statement
ACME's 10,000 employees are compensated in various local currencies (USD, EUR, GBP, JPY, INR, CAD, AUD, CHF). The system requires single-currency normalization (USD base) to compute corporate payroll totals, department benchmarks, and global pay-equity analytics.

### Decision Drivers
* **Deterministic Analytics & Auditability:** Historical analytics and financial reports must yield identical results across consecutive runs without currency rate fluctuations invalidating past reports.
* **Zero External Dependencies & High Availability:** System uptime and latency must not depend on third-party FX rate providers (e.g., OpenExchangeRates, Fixer.io, Bloomberg API).
* **Throughput & Latency:** Converting 10,000 employee compensation rows during dynamic analytics aggregation must execute in sub-millisecond time.
* **Cost & API Rate Limits:** Zero external operational API costs and rate limiting concerns.

### Considered Options
1. **Static In-Memory Exchange Rate Registry with DB Seeding (Selected)**
2. **Live External FX API Integration with Runtime Polling**
3. **Scheduled Nightly Sync with External FX Provider**
4. **Client-Side Currency Conversion in Browser**

### Decision Outcome
**Adopted a Seeded, Static Exchange Rate Registry** initialized on application startup from reference data and persisted in the `exchange_rates` database table. An in-memory, thread-safe `ConcurrentHashMap` registry provides $O(1)$ currency lookup and conversion routines.

```
+---------------------------------------------------------------+
|                       Conversion Flow                         |
|                                                               |
|  [Raw Salary: 100,000 EUR]                                    |
|             |                                                 |
|             v                                                 |
|  +---------------------------------------------------------+  |
|  |        StaticExchangeRateRegistry (Thread-Safe)         |  |
|  |  EUR -> USD = 1.08500000                                |  |
|  |  GBP -> USD = 1.27200000                                |  |
|  |  JPY -> USD = 0.00670000                                |  |
|  +----------------------------+----------------------------+  |
|                               | O(1) Lookup                   |
|                               v                               |
|               [Normalized Salary: 108,500 USD]                |
+---------------------------------------------------------------+
```

### Reference Exchange Rate Baseline

| Currency Code | Currency Name | Fixed Base Rate to USD |
| :--- | :--- | :--- |
| **USD** | US Dollar (Base) | `1.00000000` |
| **EUR** | Euro | `1.08500000` |
| **GBP** | British Pound | `1.27200000` |
| **CHF** | Swiss Franc | `1.13500000` |
| **CAD** | Canadian Dollar | `0.74200000` |
| **AUD** | Australian Dollar | `0.65500000` |
| **INR** | Indian Rupee | `0.01200000` |
| **JPY** | Japanese Yen | `0.00670000` |

### Tradeoffs & Consequences

#### Positive Consequences (Pros)
* **Total Determinism:** Compensation analytics, percentile metrics, and outlier detection are 100% reproducible across all environments and audit cycles.
* **Zero Network Latency & Failure Modes:** No network calls to third-party endpoints; no risk of rate limiting, outage, or credential exposure.
* **Sub-Millisecond Computation:** Converting 10,000 records in-memory takes $< 1.2\text{ ms}$.
* **Air-Gapped & Offline Capable:** The entire system functions fully offline or in isolated corporate intranet environments.

#### Negative Consequences & Mitigations (Cons)
* **Currency Drift Against Real-Time Forex Markets:** Static rates do not reflect daily Forex market movements.
  * *Mitigation:* An administrative API endpoint (`PUT /api/v1/exchange-rates/{currency}`) allows manual or automated periodic rate updates with effective dating, preserving the benefits of controlled rate propagation.

---

## ADR 03: Aggregation Execution Layer (Database SQL vs. In-Memory Java Streams)

### Status
**Accepted**

### Context & Problem Statement
The analytics engine must calculate comprehensive statistical metrics across 10,000 employees globally and per department:
- Parametric metrics: Mean ($\mu$), Standard Deviation ($\sigma$), Total Payroll, Headcount, Min, Max.
- Non-parametric order statistics: Median ($P_{50}$), 25th Percentile ($P_{25}$), 75th Percentile ($P_{75}$), 90th Percentile ($P_{90}$).
- Statistical outlier detection: Interquartile Range (IQR) lower/upper fences and Z-Score anomaly scores.

### Decision Drivers
* **SQLite Feature Constraints:** SQLite lacks native percentile functions (`PERCENTILE_CONT`, `MEDIAN`) and mathematical standard deviation aggregates (`STDDEV`).
* **Multi-Currency Normalization:** Salaries are stored in local currencies and must be dynamically normalized to USD before percentile and median sorting.
* **Computational Efficiency:** 10,000 numeric values (as 64-bit doubles or `BigDecimal`) require $< 1\text{ MB}$ of memory and can be sorted/analyzed in Java in under $5\text{ ms}$.

### Considered Options
1. **Hybrid Strategy: SQL Index Scans for Grouping/Filtering + In-Memory Java Streams for Statistical Analytics (Selected)**
2. **Pure Database SQL using Custom SQLite C Extensions**
3. **Pure In-Memory (Load all entities into memory on every request)**
4. **Client-Side Browser Processing (Frontend computes percentiles and outliers)**

### Decision Outcome
**Adopted a Hybrid Architectural Execution Model**:
1. **Database Layer (SQL / JPA):** Executes indexed query filtering (e.g. active employees, department filter, date ranges) and projection of primitive salary tuples (`base_salary`, `currency`, `department`, `grade_level`).
2. **Service Layer (Java 17/21 Streams & StatisticalMath Utility):** Performs multi-currency normalization into primitive double arrays, followed by in-memory single-pass statistical calculations (Quickselect / TimSort for percentiles, standard deviation, and IQR fence evaluations).
3. **Caffeine Cache:** Statistical summaries are cached for 60 seconds and invalidated upon employee mutations (`@CacheEvict`).

```
+---------------------------------------------------------------------------------+
|                        Hybrid Execution Architecture                            |
|                                                                                 |
|  +---------------------------------------------------------------------------+  |
|  | 1. SQLite Database Layer                                                  |  |
|  |    SELECT base_salary, currency, department, grade_level FROM employees   |  |
|  |    WHERE status = 'ACTIVE' (Utilizing Covering B-Tree Index)              |  |
|  +-------------------------------------+-------------------------------------+  |
|                                        | Fast Streaming Projection              |
|                                        v                                        |
|  +---------------------------------------------------------------------------+  |
|  | 2. Service Layer (In-Memory Processing)                                   |  |
|  |    a. Normalization: Apply Static FX Rate -> USD vector                   |  |
|  |    b. Metrics: Mean, StdDev, Total Payroll                                |  |
|  |    c. Order Statistics: Sort USD vector -> P25, P50 (Median), P75, P90     |  |
|  |    d. Anomaly Engine: Compute IQR Fences & Z-Scores                       |  |
|  +-------------------------------------+-------------------------------------+  |
|                                        | Caching (@Cacheable)                   |
|                                        v                                        |
|  +---------------------------------------------------------------------------+  |
|  | 3. Response DTO Serialization (< 15ms total latency)                      |  |
|  +---------------------------------------------------------------------------+  |
+---------------------------------------------------------------------------------+
```

### Tradeoffs & Consequences

#### Positive Consequences (Pros)
* **Complete Statistical Accuracy:** Full support for exact linear interpolation percentiles and IQR outlier detection without database engine limitations.
* **High Performance at 10,000 Scale:** In-memory sorting and processing of 10,000 elements completes in $< 3.5\text{ ms}$ on modern JVMs.
* **Separation of Concerns:** Complex business formulas (salary bands, outlier severity scoring) reside purely in testable Java domain services rather than complex, non-portable SQL scripts.
* **Reduced Database CPU Load:** Offloads computational sort/math operations from the SQLite single-file lock to the multi-threaded JVM heap.

#### Negative Consequences & Mitigations (Cons)
* **JVM Heap Allocation:** Loading 10,000 primitive projection records allocates ~2 MB of temporary heap during request execution.
  * *Mitigation:* Projections fetch lightweight records/interfaces containing only the 4 required columns (not full Hibernate entity graphs), minimizing GC pressure. In combination with Caffeine caching, repeat requests incur 0 ms database execution and zero allocation.

---

## ADR 04: Employee Lifecycle & Deletion Strategy (Soft Delete / Deactivation vs. Hard Delete)

### Status
**Accepted**

### Context & Problem Statement
In enterprise human resource and payroll systems, employees regularly depart, transition to leave, or terminate employment. Deleting employee records physically from the database would destroy compensation history, skew historical year-over-year analytics, break audit trails, and risk foreign key reference cascades.

### Decision Drivers
* **Regulatory Compliance & Auditability:** Labor laws and accounting standards (e.g. SOX, GDPR retention periods) require preserving historical payroll and employment records.
* **Analytical Continuity:** Historical compensation analysis must retain historical payroll snapshots without data loss.
* **Accidental Data Loss Prevention:** Protection against accidental cascading data destruction.

### Considered Options
1. **Status-Driven Lifecycle & Soft Deactivation (`status` enum / `active` boolean) (Selected)**
2. **Physical Hard Delete (`DELETE FROM employees WHERE id = ?`)**
3. **Database-Level Shadow Audit Tables (`employees_history` / Temporal Tables)**

### Decision Outcome
**Adopted a Status-Driven Soft Deletion / Deactivation Strategy**. 
* The `Employee` entity maintains an explicit `status` field (`ACTIVE`, `ON_LEAVE`, `TERMINATED`) and an indexed `status` column.
* Standard `DELETE /api/v1/employees/{id}` operations transition the record status to `TERMINATED` and update `updated_at` timestamp.
* Query repositories use Spring Data JPA Specifications to filter active workforce records by default while providing explicit administrative toggles to include terminated staff in audit views.

```
+-----------------------------------------------------------------------------+
|                          Employee Lifecycle States                          |
|                                                                             |
|            +---------------+                                                |
|  Create -> |    ACTIVE     | <---------------+                              |
|            +-------+-------+                 | (Reactivate)                 |
|                    |                         |                              |
|                    v                         |                              |
|            +---------------+                 |                              |
|            |   ON_LEAVE    | ----------------+                              |
|            +-------+-------+                                                |
|                    |                                                        |
|                    | (Deactivate / Soft Delete)                             |
|                    v                                                        |
|            +---------------+                                                |
|            |  TERMINATED   | (Record Preserved in DB & Historical Audits)   |
|            +---------------+                                                |
+-----------------------------------------------------------------------------+
```

### Tradeoffs & Consequences

#### Positive Consequences (Pros)
* **Zero Data Loss:** Complete preservation of compensation records, historical hiring dates, and department payroll audit trails.
* **Reversible Operations:** Accidental deactivations can be immediately restored by updating the status back to `ACTIVE`.
* **Consistent Historical Aggregations:** Analytical queries can accurately model historical payroll at any past point in time without missing data anomalies.

#### Negative Consequences & Mitigations (Cons)
* **Query Filter Discipline:** All active employee queries must explicitly incorporate `WHERE status = 'ACTIVE'`.
  * *Mitigation:* Encapsulated in standard `EmployeeSpecification.isActive()` and indexed via `CREATE INDEX idx_emp_status ON employees(status);`, preventing slow table scans and human error.
* **Storage Footprint Growth:** Terminated records continue to occupy disk space.
  * *Mitigation:* At 10,000 employee scale, total database size is $< 15\text{ MB}$, making disk consumption negligible.

---

## 5. Decision Tradeoff Matrix Summary

| Dimension | ADR 01 (SQLite WAL) | ADR 02 (Static FX Registry) | ADR 03 (Hybrid Aggregation) | ADR 04 (Soft Delete / Status) |
| :--- | :--- | :--- | :--- | :--- |
| **Primary Advantage** | Zero-config deployment & high read throughput | 100% deterministic, zero network failure modes | Full percentile math accuracy & sub-5ms latency | Full audit compliance & zero accidental data loss |
| **Compromise Made** | Single-writer write concurrency model | Lacks real-time Forex live currency market tick | In-memory CPU/heap utilization for sorting | Queries require explicit active status filtering |
| **Operational Impact** | Eliminates external database infrastructure | Zero external API dependencies or costs | Memory allocations capped at $< 2\text{ MB}$ per query | Negligible storage growth ($< 15\text{ MB}$) |
| **Scale Suitability** | Optimized for 10,000 – 50,000 records | Universal across all workforce scales | Up to 100,000 in-memory elements | Enterprise-grade lifecycle standard |

---

## 6. Architecture Evolution Roadmap (V2 Triggers)

The following triggers define the thresholds when current v1 decisions should be re-architected for subsequent major releases:

```mermaid
graph TD
    A[Scale & Operational Triggers] --> B{Workforce > 100,000?}
    A --> C{Multi-Region Distributed Writers?}
    A --> D{Real-Time FX Market Trading?}

    B -->|Yes| R1[Migrate SQLite to PostgreSQL 16 + Citus Partitioning]
    C -->|Yes| R2[Implement Distributed Locking & Aurora Multi-Master]
    D -->|Yes| R3[Integrate Event-Driven Kafka FX Rate Stream]

    B -->|No| S1[Retain v1 Architecture: Optimal & Performant]
    C -->|No| S1
    D -->|No| S1

    classDef trigger fill:#FEF3C7,stroke:#D97706,stroke-width:2px,color:#92400E;
    classDef decision fill:#E0F2FE,stroke:#0284C7,stroke-width:2px,color:#0369A1;
    classDef retain fill:#DCFCE7,stroke:#16A34A,stroke-width:2px,color:#166534;
    classDef migrate fill:#F3E8FF,stroke:#9333EA,stroke-width:2px,color:#6B21A8;

    class A trigger;
    class B,C,D decision;
    class S1 retain;
    class R1,R2,R3 migrate;
```
