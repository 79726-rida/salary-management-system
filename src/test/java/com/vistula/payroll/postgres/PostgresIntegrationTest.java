package com.vistula.payroll.postgres;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.vistula.payroll.model.Employee;
import com.vistula.payroll.repository.DepartmentRepository;
import com.vistula.payroll.repository.EmployeeRepository;
import com.vistula.payroll.service.DuplicatePayslipException;
import com.vistula.payroll.service.PayrollRunService;
import java.time.YearMonth;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Runs the application against a real PostgreSQL in Docker: Flyway applies
 * V1 + V2, Hibernate validates the entities against that schema, and the
 * database constraints are exercised directly with SQL.
 *
 * <p>Skipped automatically (not failed) when Docker is not available.
 */
@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
@TestPropertySource(properties = {
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class PostgresIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private DepartmentRepository departmentRepository;
    @Autowired
    private EmployeeRepository employeeRepository;
    @Autowired
    private PayrollRunService payrollRunService;

    @Test
    void flywayMigrationsCreateSchemaAndSeedData() {
        Integer applied = jdbc.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE success", Integer.class);
        assertThat(applied).isEqualTo(2);
        assertThat(departmentRepository.existsByNameIgnoreCase("finance")).isTrue();
        assertThat(employeeRepository.count()).isGreaterThanOrEqualTo(4);
    }

    @Test
    void checkConstraintRejectsNegativeSalaryAtDatabaseLevel() {
        assertThatThrownBy(() -> jdbc.update("""
                INSERT INTO employee (full_name, email, job_title, base_salary, contract_type, hire_date)
                VALUES ('Bad', 'bad@example.com', 'X', -1, 'B2B', DATE '2025-01-01')
                """)).hasMessageContaining("check");
    }

    @Test
    void payrollRunIsAtomicOnPostgres() {
        Long engineering = departmentRepository.findAll().stream()
                .filter(d -> d.getName().equals("Engineering")).findFirst().orElseThrow().getId();
        YearMonth period = YearMonth.of(2030, 1);

        payrollRunService.runForDepartment(engineering, period);
        assertThatThrownBy(() -> payrollRunService.runForDepartment(engineering, period))
                .isInstanceOf(DuplicatePayslipException.class);

        Integer payslips = jdbc.queryForObject(
                "SELECT COUNT(*) FROM payslip WHERE period = ?", Integer.class, period.toString());
        Employee any = employeeRepository.findAll().getFirst();
        assertThat(any).isNotNull();
        assertThat(payslips).isEqualTo(2); // the second run added nothing
    }
}
