# Salary Management System

A payroll/salary management system built for the Vistula IT Elective
**Shared Semester Project**. It lets an HR administrator manage
departments and employees, and generate payslips with real,
rule-based tax/contribution calculations — not bare CRUD.

> ⚠️ **Not legal or tax advice.** The contribution/tax rates in
> [`PayrollCalculator`](src/main/java/com/vistula/payroll/service/PayrollCalculator.java)
> are a deliberately simplified model inspired by the Polish payroll
> structure, for demonstration purposes only.

## Presentation

| | |
|---|---|
| **Topic** | Java Spring Boot architecture: MVC, service and repository layers, DTO vs entity |
| **Authors / student IDs** | Ziad Karoune (79761) · Rida El Kouri (79726) · Meryem Abbassi (79757) |
| **Recording (YouTube)** | _TODO: link_ |
| **Slides (.pptx)** | _TODO: link to the .pptx in this repository_ |

**Learning objectives:** explain the request lifecycle in Spring MVC; contrast MVC (HTML) with REST (JSON);
separate controller / service / repository responsibilities; use constructor dependency injection;
distinguish DTOs from entities; validate input and map errors to HTTP; persist with JPA and Flyway on
PostgreSQL; use transactions; test each layer.

**Outline:** 1. Architecture and layers → 2. Request lifecycle → 3. MVC vs REST → 4. Dependency injection →
5. DTO vs entity → 6. Validation → 7. Persistence (JPA, PostgreSQL, Flyway, SQL) → 8. Error handling →
9. Transactions → 10. Testing → 11. Server-side UI vs SPA → 12. Live demo (CRUD + invalid requests).

**Sources:** Spring Framework reference (Web MVC, Transactions), Spring Boot reference, Spring Data JPA
reference, Jakarta Bean Validation 3 spec, RFC 9457 (Problem Details), Flyway docs, Testcontainers docs,
PostgreSQL 17 docs.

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

Server-rendered Spring MVC **and** a JSON REST API, both on top of the same service and repository layers:

```
Browser ──(HTML forms)──▶ @Controller ─────┐
                                           ├─▶ @Service ─▶ Spring Data JPA repository ─▶ H2 / PostgreSQL
SPA / curl ──(JSON)──▶ @RestController ────┘   (rules,       (derived queries)
                                                @Transactional)
```

| Package | Role |
|---|---|
| `controller` | `@Controller` classes returning Thymeleaf views; `controller.form` holds the form DTOs (`EmployeeForm`, `DepartmentForm`, `PayslipGenerationForm`) |
| `restapi` | `@RestController` classes under `/api/**`; `restapi.dto` holds request and response DTOs; `RestExceptionHandler` produces RFC 9457 problem details |
| `service` | Business logic and transactions: `DepartmentService`, `EmployeeService`, `PayslipService`, `PayrollRunService`, `PayrollCalculator`; domain exceptions |
| `repository` | Spring Data JPA interfaces |
| `model` | JPA entities `Department`, `Employee`, `Payslip` |
| `config` | `DemoDataSeeder`, `RequestLoggingFilter` (request id + timing, runs before the DispatcherServlet) |

Also in the repository:

- [docs/sql/reporting-queries.sql](docs/sql/reporting-queries.sql): practical PostgreSQL queries (joins, aggregates, window function, anti-join)
- [docs/api-demo.http](docs/api-demo.http): ready-to-send valid **and invalid** API requests

### Layers (diagram)

```mermaid
flowchart LR
    B[Browser<br/>HTML forms] -->|GET/POST form| MVC["@Controller<br/>controller/*"]
    S[SPA / curl / Postman] -->|JSON| REST["@RestController<br/>restapi/*"]
    MVC --> SVC["@Service<br/>service/*<br/>business rules + @Transactional"]
    REST --> SVC
    SVC --> REPO["Spring Data JPA<br/>repository/*"]
    REPO --> DB[(H2 / PostgreSQL)]
    MVC -.->|Model| V[Thymeleaf templates]
    REST -.->|DTO| J[Jackson JSON]
```

| Layer | Package | Knows about | Must NOT |
|---|---|---|---|
| Web (HTML) | `controller`, `controller.form` | HTTP, forms, views, services | touch repositories, contain business rules |
| Web (JSON) | `restapi`, `restapi.dto` | HTTP, JSON DTOs, services | touch repositories, return entities |
| Service | `service` | entities, repositories, other services | know about HTTP, views or JSON |
| Persistence | `repository`, `model` | JPA, the database | know about services or the web |

Both controllers call the **same** services, so a rule (e.g. "one payslip per employee per month")
is written once and enforced for the browser and the API alike.

### Request lifecycle

```mermaid
sequenceDiagram
    participant C as Client
    participant T as Tomcat
    participant F as RequestLoggingFilter
    participant D as DispatcherServlet
    participant H as Controller
    participant V as Bean Validation
    participant S as Service (@Transactional proxy)
    participant R as Repository
    participant DB as Database

    C->>T: POST /api/employees (JSON)
    T->>F: filter chain (assign X-Request-Id)
    F->>D: doFilter
    D->>D: HandlerMapping finds EmployeeRestController.create
    D->>H: HttpMessageConverter: JSON -> EmployeeRequest
    H->>V: @Valid
    alt invalid
        V-->>D: MethodArgumentNotValidException
        D-->>C: 400 problem+json (RestExceptionHandler)
    end
    H->>S: create(command)
    S->>S: begin transaction
    S->>R: existsByEmailIgnoreCase / save
    R->>DB: SQL
    S->>S: commit (or rollback on RuntimeException)
    S-->>H: Employee entity
    H-->>D: EmployeeDto
    D-->>F: Jackson writes JSON, 201 + Location
    F-->>C: log "POST /api/employees -> 201 (12 ms)"
```

For the HTML side the flow is the same up to the controller; it then returns a **view name**,
Thymeleaf renders HTML on the server, and a successful POST answers with a **redirect**
(Post/Redirect/Get) so a browser refresh does not resubmit the form.

### Dependency injection

Every collaborator is passed through the **constructor** (no field `@Autowired`):

```java
public EmployeeService(EmployeeRepository employeeRepository,
                       PayslipRepository payslipRepository,
                       DepartmentService departmentService) { ... }
```

Spring builds the object graph at start-up. Because dependencies are plain constructor arguments,
unit tests can pass mocks directly (`PayslipServiceTest`, `EmployeeServiceTest`) without starting Spring.

### DTO vs entity

| | Entity (`model`) | Input DTO | Output DTO |
|---|---|---|---|
| Example | `Employee` | `EmployeeForm` (HTML), `EmployeeRequest` (JSON) | `EmployeeDto` |
| Shaped by | database tables | what the user may send | what the client needs to see |
| References | `Department` object | `departmentId` | `departmentId` + `departmentName` |
| Why separate | — | no mass assignment of `id`; input-only rules (`@PastOrPresent`, max length) | no lazy-loading / recursion problems; API stays stable when the table changes |

Both input DTOs become one `EmployeeCommand`, so the service doesn't care whether data came from a form or JSON.

### Database schema

```mermaid
erDiagram
    DEPARTMENT ||--o{ EMPLOYEE : employs
    EMPLOYEE ||--o{ PAYSLIP : "is paid by"
    DEPARTMENT {
        bigint id PK
        varchar name UK
    }
    EMPLOYEE {
        bigint id PK
        varchar full_name
        varchar email UK
        varchar job_title
        numeric base_salary "CHECK > 0"
        varchar contract_type "CHECK enum"
        date hire_date
        bigint department_id FK
    }
    PAYSLIP {
        bigint id PK
        bigint employee_id FK
        varchar period "yyyy-MM"
        numeric allowance
        numeric bonus
        numeric gross_salary
        numeric social_insurance
        numeric health_insurance
        numeric income_tax
        numeric net_salary
        timestamp generated_at
    }
```

`UNIQUE (employee_id, period)` on `payslip` backs the duplicate-payslip rule in the database.
The PostgreSQL schema is in [`db/migration/V1__create_schema.sql`](src/main/resources/db/migration/V1__create_schema.sql);
example reporting SQL is in [`sql/reporting-queries.sql`](docs/sql/reporting-queries.sql).

### Validation and error handling

Validation happens at three levels, each catching what the one before can't:

1. **Syntactic, on the input DTO**: Bean Validation (`@NotBlank`, `@Email`, `@DecimalMin`, `@PastOrPresent`).
   HTML: `BindingResult` re-renders the form with messages. JSON: 400 with a list of field errors.
2. **Business, in the service**: rules that need the database (unique e-mail, department still has
   employees, payslip already exists) throw `BusinessRuleException` → form error / flash message / 409.
3. **Database constraints**: `UNIQUE`, `CHECK`, `FOREIGN KEY`. These catch races and bugs;
   `DataIntegrityViolationException` → 409.

| Exception | HTML response | REST response |
|---|---|---|
| Bean Validation failure | form re-rendered with field errors | 400 + `errors[]` |
| Malformed JSON / bad enum / bad type | — | 400 |
| `ResourceNotFoundException` | `error-not-found.html`, 404 | 404 |
| `BusinessRuleException` | form error or flash message | 409 |
| `DataIntegrityViolationException` | `error.html` | 409 |
| anything else | `error.html`, 500 | 500, logged, no stack trace leaked |

REST errors use RFC 9457 `application/problem+json`.

### Transactions

- Services are annotated `@Transactional(readOnly = true)` at class level; write methods override it with `@Transactional`.
- `PayrollRunService.runForDepartment` generates payslips for a whole department in **one**
  transaction. If any employee fails (already paid that month), the `RuntimeException` leaves the
  proxy and Spring **rolls back** the payslips already inserted for the others.
  `PayrollRunTransactionTest` and `PostgresIntegrationTest` prove it.
- `spring.jpa.open-in-view=false`: the persistence context closes when the service returns,
  so views can't trigger hidden lazy-loading queries.

### Design decisions

| # | Decision | Alternatives | Why | Trade-off |
|---|---|---|---|---|
| 1 | **Controller → Service → Repository**; controllers never touch repositories | Fat controllers calling repositories | One place for each rule; MVC and REST share it; services can be unit-tested without HTTP | More classes for simple CRUD |
| 2 | **Separate input DTOs (`EmployeeForm`, `EmployeeRequest`) and output DTOs (`EmployeeDto`)** | Bind / return entities | Blocks mass assignment, avoids lazy-loading and JSON recursion, API independent of schema | Mapping code |
| 3 | **Service command (`EmployeeCommand`)** that both input DTOs map to | Service accepts `EmployeeForm` | Service layer has no dependency on the web layer | One more small record |
| 4 | **Server-rendered UI (Thymeleaf) + JSON API side by side** | SPA only, or MVC only | Shows both models over the same core; UI works without JavaScript | Two presentation layers to maintain |
| 5 | **RFC 9457 Problem Details** for REST errors | Custom `{message}` body | Standard, machine-readable, includes `type`, `status`, `instance` | Slightly more verbose |
| 6 | **Business errors as exceptions** (`BusinessRuleException`, `ResourceNotFoundException`) | Return codes / `Optional` up to the controller | Keeps happy path readable; one global mapping to HTTP status; triggers rollback | Exceptions for control flow |
| 7 | **Rule checked in the service AND enforced by a DB constraint** (unique payslip per month) | Only one of them | Service gives a friendly message; DB catches concurrent requests | Duplicate logic |
| 8 | **Flyway migrations + `ddl-auto=validate`** for PostgreSQL | `ddl-auto=update` | Reviewed, versioned, repeatable schema; Hibernate can't silently alter production tables | Each schema change needs a migration |
| 9 | **H2 by default, PostgreSQL via profile** | PostgreSQL only | `./mvnw spring-boot:run` works with zero setup; Postgres for the realistic demo | Two databases to keep compatible (covered by Testcontainers test) |
| 10 | **Class-level `@Transactional(readOnly = true)`** on services | No annotations on reads | Consistent reads, Hibernate skips dirty checking, intent is explicit | Must remember `@Transactional` on writes |
| 11 | **`open-in-view=false`** | Spring Boot default (true) | No hidden queries during view rendering; DB connection released early | Must load what a view needs inside the service |
| 12 | **Constructor injection only** | Field `@Autowired` | Immutable, explicit dependencies, testable with plain `new` | Longer constructors |
| 13 | **Testcontainers for PostgreSQL tests**, skipped without Docker | H2 only in tests | Tests the real SQL dialect, Flyway scripts and constraints | Needs Docker (CI has it) |
| 14 | **Payslips are immutable and block employee deletion** | Cascade delete | Payroll records must be kept | Employees with history can't be removed |

### Server-side rendering vs single-page application

The app ships **both** over the same service layer:

- **Server-rendered**: `/employees` (Thymeleaf). The server returns finished HTML.
- **SPA**: `/spa.html` + `/js/spa.js`. A static page whose JavaScript calls `/api/employees` and builds the DOM.

Open them side by side, then open the browser's Network tab to see the difference.

| Aspect | Thymeleaf (server-side) | SPA (`spa.html`) |
|---|---|---|
| What the server sends | full HTML per page | static HTML/JS once, then JSON |
| Where rendering happens | server | browser |
| Navigation | full page load per click | DOM updated in place |
| Form validation | server Bean Validation → re-rendered form | same server rules, returned as 400 `errors[]` and drawn by JS |
| Works without JavaScript | yes | no |
| First load / SEO | fast first paint, indexable | blank until JS runs |
| Interactivity | limited without extra JS | rich, no reloads |
| Security defaults | output auto-escaped by Thymeleaf | must use `textContent`, not `innerHTML` (as `spa.js` does) |
| State | on the server (model per request) | in the browser |
| Reuse by other clients | no (HTML) | yes: mobile apps and scripts use the same JSON |
| Complexity | one codebase, one language | API contract + client code (often a separate build) |

**When to choose which:** server-rendered fits admin and back-office tools, content sites and
small teams. A SPA fits highly interactive UIs and products with several clients (web + mobile)
sharing one API. Exposing a JSON API next to server-rendered pages, as this project does, keeps both options open.

## Features

- **List / detail / edit / delete** for departments and employees, in the UI and the API
- **Payslip generation** with tax breakdown; a duplicate employee + month is rejected
- **Department payroll run**: pays every employee of a department in one transaction; one failure rolls back the whole run
- **Validation** on three levels: Bean Validation on DTOs, business rules in services, DB constraints
- **Error handling**: field errors on forms, flash messages, 404 page; REST returns 400/404/405/409/415/500 as `application/problem+json`
- **Pagination and sorting**: `GET /api/employees?page=0&size=10&sort=baseSalary,desc`
- **SPA comparison page**: `/spa.html` (plain JavaScript + fetch, same API, same server-side validation)

## Tech stack

Java 21 · Spring Boot 4.2 · Spring MVC · Spring Data JPA (Hibernate) · Thymeleaf · Bean Validation ·
H2 (default) · PostgreSQL 17 + Flyway (profile `postgres`) · JUnit 5 · Mockito · MockMvc · Testcontainers ·
GitHub Actions · Maven

## Prerequisites

- JDK 21+
- (optional) Docker, for the PostgreSQL profile and the Testcontainers tests

## Run (zero setup, H2)

```bash
./mvnw spring-boot:run
```

Open **http://localhost:8080**. Demo data (2 departments, 3 employees) is seeded on first start.
H2 console: `http://localhost:8080/h2-console` (JDBC URL `jdbc:h2:file:./data/salary-management`, user `sa`, empty password).

## Run with PostgreSQL

```bash
docker compose up -d
```

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=postgres
```

Flyway applies [`V1__create_schema.sql`](src/main/resources/db/migration/V1__create_schema.sql) and
[`V2__seed_demo_data.sql`](src/main/resources/db/migration/V2__seed_demo_data.sql); Hibernate only validates the schema.
The credentials in `docker-compose.yml` are local-development defaults, not secrets. Override them with
`DB_URL`, `DB_USER` and `DB_PASSWORD`.

Open a SQL shell:

```bash
docker compose exec db psql -U payroll payroll
```

## Tests

```bash
./mvnw test
```

| Test | Type | What it proves |
|---|---|---|
| `PayrollCalculatorTest` | unit | tax/contribution maths, both brackets |
| `PayslipServiceTest`, `EmployeeServiceTest`, `DepartmentServiceTest` | unit (Mockito, no Spring) | business rules: duplicates, safe deletion, not-found |
| `RepositoryTest` | `@DataJpaTest` slice | derived queries, unique constraint on payslips |
| `CrudPagesIntegrationTest`, `PayslipFlowIntegrationTest` | MockMvc, full context | list/detail/edit/delete pages, invalid forms, 404 page |
| `RestApiFlowIntegrationTest` | MockMvc, full context | REST CRUD, pagination, Location and request-id headers |
| `RestErrorHandlingTest` | MockMvc, full context | every invalid request returns the right status + problem JSON |
| `PayrollRunTransactionTest` | integration | rollback of a failed payroll run |
| `PostgresIntegrationTest` | Testcontainers | Flyway migrations, CHECK constraints, rollback on real PostgreSQL (skipped without Docker) |

CI ([`.github/workflows/ci.yml`](.github/workflows/ci.yml)) runs the whole suite, including PostgreSQL, on every push.

## API

Base URL `http://localhost:8080/api`

| Method | Path | Result |
|---|---|---|
| GET | `/departments` | list with employee counts |
| GET | `/departments/{id}` | one department |
| GET | `/departments/{id}/employees` | its employees |
| POST | `/departments` | 201 + Location |
| PUT | `/departments/{id}` | rename |
| DELETE | `/departments/{id}` | 204, or 409 if it still has employees |
| POST | `/departments/{id}/payroll-runs` | pay the whole department for `{"period":"yyyy-MM"}` atomically |
| GET | `/employees?page=&size=&sort=` | paginated list |
| GET | `/employees/{id}` | one employee |
| GET | `/employees/{id}/payslips` | payslip history |
| POST | `/employees` | 201 + Location |
| PUT | `/employees/{id}` | replace |
| DELETE | `/employees/{id}` | 204, or 409 if payslips exist |
| GET | `/payslips?period=yyyy-MM` | list, optionally filtered |
| GET | `/payslips/{id}` | one payslip |
| POST | `/payslips` | generate, 409 on duplicate month |

```bash
# Create an employee
curl -i -X POST http://localhost:8080/api/employees \
  -H "Content-Type: application/json" \
  -d '{"fullName":"Jan Kowalski","email":"jan.kowalski@example.com","jobTitle":"Marketing Specialist",
       "baseSalary":7000.00,"contractType":"EMPLOYMENT_CONTRACT","hireDate":"2026-01-15","departmentId":1}'
```

### Demonstrating an invalid request

```bash
curl -i -X POST http://localhost:8080/api/employees \
  -H "Content-Type: application/json" \
  -d '{"fullName":"","email":"not-an-email","jobTitle":"Dev","baseSalary":-100,"hireDate":"2999-01-01"}'
```

```http
HTTP/1.1 400
Content-Type: application/problem+json

{
  "type": "https://payroll.example/problems/validation",
  "title": "Validation failed",
  "status": 400,
  "detail": "4 field(s) are invalid",
  "instance": "/api/employees",
  "timestamp": "...",
  "errors": [
    {"field": "fullName", "message": "Full name is required"},
    {"field": "email", "message": "Email must be a valid address"},
    {"field": "baseSalary", "message": "Base salary must be positive"},
    {"field": "hireDate", "message": "Hire date cannot be in the future"}
  ]
}
```

The same rules show up as red field messages if you submit the HTML form at `/employees/new`
with those values. More invalid cases (malformed JSON, `/api/employees/abc`, unknown enum,
duplicate payslip, deleting a non-empty department) are in [docs/api-demo.http](docs/api-demo.http).

## Screenshots

Dashboard:
![Dashboard](docs/screenshots/dashboard.jpg)

Employee list:
![Employees](docs/screenshots/employees.jpg)

Generated payslip:
![Payslip](docs/screenshots/payslip-view.jpg)

## Running the demo

The app runs locally on **http://localhost:8080** (H2 or PostgreSQL profile, see above).
No hosted deployment.

## Authors & individual contributions

This is a **shared semester project** with Git collaboration evidence
(commits **and** pull requests from team members).

1. **Ziad Karoune** ([@79761-ziad](https://github.com/79761-ziad)), student ID 79761:
   layered architecture refactor (service layer, controller → service →
   repository), form/request DTOs separated from JPA entities, employee and
   department detail pages, full REST CRUD with pagination, RFC 9457 error
   handling, atomic department payroll run (transactions), request logging,
   PostgreSQL profile with Flyway migrations and docker-compose, unit /
   repository / Testcontainers tests, GitHub Actions CI, SPA comparison page,
   and the architecture documentation in this README.
2. **Rida El Kouri** ([@79726-rida](https://github.com/79726-rida)), student ID 79726:
   built the original application: data model, business logic
   (`PayrollCalculator`, duplicate-payslip rule), MVC web UI, REST API and
   the first test suite.
3. **Meryem Abbassi** ([@79757-meriem](https://github.com/79757-meriem)), student ID 79757:
   contributes through a fork and pull requests into this repository;
   pull requests are cross-reviewed by the team.

## Status against the grading ladder

| Requirement | Status |
|---|---|
| Working MVP, new repo | ✅ |
| Meaningful workflow (not bare CRUD) | ✅ payslip generation with real tax logic + uniqueness rule |
| Backend REST API | ✅ `/api/departments`, `/api/employees`, `/api/payslips` |
| Persistent storage, functional CRUD | ✅ H2 (default) and PostgreSQL + Flyway |
| Validation | ✅ Jakarta Bean Validation on entities + DTOs |
| Automated tests | ✅ unit, repository slice, MockMvc, transaction and Testcontainers tests, run in CI |
| README (functionality/architecture/setup/API/screenshots) | ✅ this file |
| Public deployment | ❌ pending |
| Team collaboration evidence | ✅ done |
| Individual defence | not yet applicable |
