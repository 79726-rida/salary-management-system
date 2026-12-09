# Salary Management System

A payroll/salary management system built for the Vistula IT Elective
**Shared Semester Project**. It lets an HR administrator manage
departments and employees, and generate payslips with real,
rule-based tax/contribution calculations — not bare CRUD.

> ⚠️ **Not legal or tax advice.** The contribution/tax rates in
> [`PayrollCalculator`](src/main/java/com/vistula/payroll/service/PayrollCalculator.java)
> are a deliberately simplified model inspired by the Polish payroll
> structure, for demonstration purposes only.

## Functionality

- **Departments** — create/list/edit/delete departments.
- **Employees** — create/list/edit/delete employees, assign each to a
  department, record job title, base salary, contract type and hire date.
- **Payslip generation (the core workflow)** — pick an employee and a
  month, optionally add an allowance/bonus, and the system computes a
  full breakdown:
  1. Gross = base salary + allowance + bonus
  2. Social insurance (13.71% of gross)
  3. Health insurance (9% of gross − social insurance)
  4. Progressive income tax (12% up to 10,000 PLN of taxable base,
     32% above that)
  5. Net = gross − social insurance − health insurance − income tax
- **Business rule**: a duplicate payslip for the same employee + month
  is rejected (HTTP 409 on the REST API, a flash error message on the
  web UI) — generating payroll isn't idempotent CRUD, it's a real
  workflow with a uniqueness constraint.
- **Printable payslip view** for handing to an employee.
- **Dashboard** with live headcount, department count and the current
  month's total net payroll.

## Architecture

Classic server-rendered Spring MVC, plus a parallel JSON REST API over
the same service/repository layer:

```
Browser  ──(HTML forms, Thymeleaf views)──▶  Controller (MVC)   ─┐
                                                                  ├─▶ Service ─▶ Repository (Spring Data JPA) ─▶ H2
REST client ──(JSON)──▶  RestController (/api/**)  ──────────────┘
```

- **`model`** — JPA entities: `Department`, `Employee` (with a
  `@Transient departmentId` used purely for web-form `<select>`
  binding), `Payslip` (unique constraint on employee + period), plus a
  custom `YearMonthConverter`.
- **`repository`** — Spring Data JPA interfaces (`EmployeeRepository`,
  `DepartmentRepository`, `PayslipRepository`).
- **`service`** — `PayrollCalculator` (pure calculation logic),
  `PayslipService` (orchestrates generation + the duplicate-payslip
  business rule, throwing `DuplicatePayslipException`).
- **`controller`** — `@Controller` classes returning Thymeleaf views
  (`DepartmentController`, `EmployeeController`, `PayslipController`,
  `HomeController`), `@Valid` + `BindingResult` form validation,
  `RedirectAttributes` flash messages, `GlobalExceptionHandler` for
  HTML error pages.
- **`restapi`** — `@RestController` classes exposing the same domain
  as JSON (`DepartmentRestController`, `EmployeeRestController`,
  `PayslipRestController`), request/response DTOs under `restapi.dto`
  (kept separate from JPA entities to avoid serializing lazy
  associations), and a `RestExceptionHandler` mapping domain
  exceptions to proper HTTP status codes + JSON error bodies.
- **`config`** — `DemoDataSeeder` seeds 2 departments + 3 employees on
  first run so the app is immediately explorable.

**Persistence**: H2, file-based for normal use
(`jdbc:h2:file:./data/salary-management;AUTO_SERVER=TRUE`, survives
restarts) and in-memory for the test suite
(`src/test/resources/application.properties`). `spring.jpa.open-in-view`
is disabled, so department employee counts are resolved with an
explicit `countByDepartment` query rather than relying on a lazy
collection being accessible during view rendering.

## Tech stack

Java 21 · Spring Boot 4.2.0 · Spring MVC · Spring Data JPA (Hibernate
ORM) · Thymeleaf · Bean Validation · H2 · JUnit 5 / Mockito / MockMvc ·
Maven

## Setup & run instructions

Requirements: JDK 21+, Maven (or use the included wrapper if present).

```bash
git clone https://github.com/79726-rida/salary-management-system.git
cd salary-management-system
mvn spring-boot:run
```

The app starts on **http://localhost:8080** and seeds demo data
(2 departments, 3 employees) on first run. The H2 web console is
available at `http://localhost:8080/h2-console` (JDBC URL
`jdbc:h2:file:./data/salary-management`, user `sa`, empty password).

Run the test suite (12 tests: unit, Mockito, and MockMvc integration
tests for both the web UI and the REST API):

```bash
mvn test
```

## API examples

Base URL: `http://localhost:8080/api`

```bash
# List departments (with employee counts)
curl http://localhost:8080/api/departments

# List employees
curl http://localhost:8080/api/employees

# Create a department
curl -X POST http://localhost:8080/api/departments \
  -H "Content-Type: application/json" \
  -d '{"name": "Marketing"}'

# Create an employee
curl -X POST http://localhost:8080/api/employees \
  -H "Content-Type: application/json" \
  -d '{
        "fullName": "Jan Kowalski",
        "email": "jan.kowalski@example.com",
        "jobTitle": "Marketing Specialist",
        "baseSalary": 7000.00,
        "contractType": "EMPLOYMENT_CONTRACT",
        "hireDate": "2026-01-15",
        "departmentId": 1
      }'

# Generate a payslip
curl -X POST http://localhost:8080/api/payslips \
  -H "Content-Type: application/json" \
  -d '{"employeeId": 1, "period": "2026-12", "allowance": 500.00, "bonus": 1000.00}'
# => 201 Created, {"grossSalary":11000.00,"netSalary":7498.60,...}

# Generating the same employee+period again correctly fails:
curl -i -X POST http://localhost:8080/api/payslips \
  -H "Content-Type: application/json" \
  -d '{"employeeId": 1, "period": "2026-12", "allowance": 0, "bonus": 0}'
# => 409 Conflict, {"message":"A payslip for Jan Kowalski in 2026-12 already exists."}
```

## Screenshots

Dashboard:
![Dashboard](docs/screenshots/dashboard.jpg)

Employee list:
![Employees](docs/screenshots/employees.jpg)

Generated payslip:
![Payslip](docs/screenshots/payslip-view.jpg)

## Demo link / public deployment

**Not yet deployed.** The app currently runs locally only
(`mvn spring-boot:run`, see setup instructions above). Per the course
requirements, public deployment is mandatory for a final grade above
3.5 — this is still pending and will be addressed before submission.

## Authors & individual contributions

This is a **shared semester project**, which the course requires to be
built by a team of two with genuine Git collaboration evidence
(commits **and** pull requests from both members).

- **Rida El Kouri** ([@79726-rida](https://github.com/79726-rida)) —
  built the entire application to date: data model, business logic
  (`PayrollCalculator`, duplicate-payslip rule), MVC web UI, REST API,
  and the full test suite.
- **Partner** — not yet confirmed. The two-person collaboration
  requirement (shared commit history, cross-reviewed pull requests)
  cannot be fabricated and is intentionally left open here rather than
  faked; it will be completed once a partner joins, consistent with
  how the collaboration requirement was handled on the other Vistula
  group deliverables this semester.

## Status against the grading ladder

| Requirement | Status |
|---|---|
| Working MVP, new repo | ✅ |
| Meaningful workflow (not bare CRUD) | ✅ payslip generation with real tax logic + uniqueness rule |
| Backend REST API | ✅ `/api/departments`, `/api/employees`, `/api/payslips` |
| Persistent storage, functional CRUD | ✅ H2 (file-based) via Spring Data JPA |
| Validation | ✅ Jakarta Bean Validation on entities + DTOs |
| Automated tests | ✅ 12 tests — unit, Mockito, MockMvc (web + REST) |
| README (functionality/architecture/setup/API/screenshots) | ✅ this file |
| Public deployment | ❌ pending |
| Two-person collaboration evidence | ❌ pending a partner |
| Individual defence | not yet applicable |
