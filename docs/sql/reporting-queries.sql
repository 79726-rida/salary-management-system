-- Practical SQL against the PostgreSQL schema (docker compose exec db psql -U payroll payroll)

-- 1. Head-count and total base salary per department (LEFT JOIN keeps empty departments)
SELECT d.name, COUNT(e.id) AS employees, COALESCE(SUM(e.base_salary), 0) AS total_base_salary
FROM department d
LEFT JOIN employee e ON e.department_id = d.id
GROUP BY d.name
ORDER BY total_base_salary DESC;

-- 2. Net payroll per month, with a running total (window function)
SELECT period,
       SUM(net_salary)                                 AS net_payroll,
       SUM(SUM(net_salary)) OVER (ORDER BY period)     AS running_total
FROM payslip
GROUP BY period
ORDER BY period;

-- 3. Employees who have NOT been paid for a given month (anti-join)
SELECT e.full_name, d.name AS department
FROM employee e
LEFT JOIN department d ON d.id = e.department_id
WHERE NOT EXISTS (
    SELECT 1 FROM payslip p WHERE p.employee_id = e.id AND p.period = '2026-12'
);

-- 4. Effective deduction rate per payslip
SELECT e.full_name, p.period, p.gross_salary, p.net_salary,
       ROUND(100 * (1 - p.net_salary / p.gross_salary), 2) AS deduction_pct
FROM payslip p
JOIN employee e ON e.id = p.employee_id
ORDER BY deduction_pct DESC;

-- 5. What the unique constraint prevents (fails with 23505 unique_violation)
-- INSERT INTO payslip (employee_id, period, allowance, bonus, base_salary, gross_salary, social_insurance,
--                      health_insurance, income_tax, net_salary, generated_at)
-- SELECT employee_id, period, allowance, bonus, base_salary, gross_salary, social_insurance,
--        health_insurance, income_tax, net_salary, now() FROM payslip LIMIT 1;
