-- SQLite Initial Schema & WAL Optimization Setup
PRAGMA journal_mode = WAL;
PRAGMA synchronous = NORMAL;
PRAGMA foreign_keys = ON;

-- Employees Table
CREATE TABLE IF NOT EXISTS employees (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    first_name VARCHAR(64) NOT NULL,
    last_name VARCHAR(64) NOT NULL,
    email VARCHAR(128) NOT NULL UNIQUE,
    department VARCHAR(64) NOT NULL,
    country VARCHAR(3) NOT NULL,
    role VARCHAR(64) NOT NULL,
    salary DECIMAL(15, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version INTEGER NOT NULL DEFAULT 0
);

-- Performance Optimization Indexes for 10,000 Employees Scale
CREATE INDEX IF NOT EXISTS idx_employee_lookup ON employees (department, country, role, active);
CREATE INDEX IF NOT EXISTS idx_employee_salary ON employees (salary);
CREATE INDEX IF NOT EXISTS idx_employee_dept_salary ON employees (department, salary);
CREATE INDEX IF NOT EXISTS idx_employee_active ON employees (active);
CREATE INDEX IF NOT EXISTS idx_employee_email ON employees (email);

-- Exchange Rates Table
CREATE TABLE IF NOT EXISTS exchange_rates (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    source_currency VARCHAR(3) NOT NULL,
    target_currency VARCHAR(3) NOT NULL,
    rate DECIMAL(18, 8) NOT NULL,
    effective_date DATE NOT NULL,
    last_updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_source_target_currency UNIQUE (source_currency, target_currency)
);

CREATE INDEX IF NOT EXISTS idx_fx_source_target ON exchange_rates (source_currency, target_currency);
