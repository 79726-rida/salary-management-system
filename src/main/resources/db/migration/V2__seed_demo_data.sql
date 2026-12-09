-- V2: demo data so the PostgreSQL profile is explorable immediately.
INSERT INTO department (name) VALUES ('Engineering'), ('Sales'), ('Finance');

INSERT INTO employee (full_name, email, job_title, base_salary, contract_type, hire_date, department_id)
SELECT v.full_name, v.email, v.job_title, v.base_salary, v.contract_type, v.hire_date::date, d.id
FROM (VALUES
    ('Anna Kowalska',    'anna.kowalska@example.com',    'Backend Developer',    9500.00, 'EMPLOYMENT_CONTRACT', '2024-03-01', 'Engineering'),
    ('Piotr Nowak',      'piotr.nowak@example.com',      'Frontend Developer',   8200.00, 'EMPLOYMENT_CONTRACT', '2024-06-15', 'Engineering'),
    ('Maria Wiśniewska', 'maria.wisniewska@example.com', 'Sales Representative', 6000.00, 'CONTRACT_OF_MANDATE', '2025-01-10', 'Sales'),
    ('Tomasz Zieliński', 'tomasz.zielinski@example.com', 'Accountant',           7400.00, 'B2B',                 '2023-09-01', 'Finance')
) AS v(full_name, email, job_title, base_salary, contract_type, hire_date, department_name)
JOIN department d ON d.name = v.department_name;
