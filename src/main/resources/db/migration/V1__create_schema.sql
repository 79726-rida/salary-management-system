-- V1: initial schema (PostgreSQL). Applied by Flyway on start-up with the "postgres" profile.
-- Hibernate runs with ddl-auto=validate there: it checks the entities against this schema
-- but never changes it, so every schema change is a reviewed, versioned migration.

CREATE TABLE department (
    id   BIGSERIAL    PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    CONSTRAINT uk_department_name UNIQUE (name)
);

CREATE TABLE employee (
    id            BIGSERIAL      PRIMARY KEY,
    full_name     VARCHAR(255)   NOT NULL,
    email         VARCHAR(255)   NOT NULL,
    job_title     VARCHAR(255)   NOT NULL,
    base_salary   NUMERIC(12, 2) NOT NULL CHECK (base_salary > 0),
    contract_type VARCHAR(255)   NOT NULL
        CHECK (contract_type IN ('EMPLOYMENT_CONTRACT', 'CONTRACT_OF_MANDATE', 'B2B')),
    hire_date     DATE           NOT NULL,
    department_id BIGINT REFERENCES department (id),
    CONSTRAINT uk_employee_email UNIQUE (email)
);

CREATE INDEX idx_employee_department ON employee (department_id);

CREATE TABLE payslip (
    id               BIGSERIAL      PRIMARY KEY,
    employee_id      BIGINT         NOT NULL REFERENCES employee (id),
    period           VARCHAR(255)   NOT NULL,          -- 'yyyy-MM', mapped by YearMonthConverter
    allowance        NUMERIC(12, 2) NOT NULL CHECK (allowance >= 0),
    bonus            NUMERIC(12, 2) NOT NULL CHECK (bonus >= 0),
    base_salary      NUMERIC(12, 2) NOT NULL,
    gross_salary     NUMERIC(12, 2) NOT NULL,
    social_insurance NUMERIC(12, 2) NOT NULL,
    health_insurance NUMERIC(12, 2) NOT NULL,
    income_tax       NUMERIC(12, 2) NOT NULL,
    net_salary       NUMERIC(12, 2) NOT NULL,
    generated_at     TIMESTAMP(6)   NOT NULL,
    -- the "one payslip per employee per month" business rule, enforced by the database too
    CONSTRAINT uk_payslip_employee_period UNIQUE (employee_id, period)
);

CREATE INDEX idx_payslip_period ON payslip (period);
