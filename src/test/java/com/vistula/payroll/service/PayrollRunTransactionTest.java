package com.vistula.payroll.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.vistula.payroll.model.Department;
import com.vistula.payroll.model.Employee;
import com.vistula.payroll.repository.DepartmentRepository;
import com.vistula.payroll.repository.EmployeeRepository;
import com.vistula.payroll.repository.PayslipRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Proves the department payroll run is atomic. Deliberately NOT annotated with
 * {@code @Transactional}: the test must observe what was really committed.
 */
@SpringBootTest
class PayrollRunTransactionTest {

    @Autowired
    private PayrollRunService payrollRunService;
    @Autowired
    private PayslipService payslipService;
    @Autowired
    private DepartmentRepository departmentRepository;
    @Autowired
    private EmployeeRepository employeeRepository;
    @Autowired
    private PayslipRepository payslipRepository;

    private Department department;
    private Employee alice;
    private Employee bob;

    @BeforeEach
    void setUp() {
        department = new Department();
        department.setName("Tx Dept " + System.nanoTime());
        department = departmentRepository.save(department);
        alice = employeeRepository.save(employee("Alice Tx"));
        bob = employeeRepository.save(employee("Bob Tx"));
    }

    @Test
    void successfulRunCreatesOnePayslipPerEmployee() {
        PayrollRunResult result = payrollRunService.runForDepartment(department.getId(), YearMonth.of(2026, 1));

        assertThat(result.payslips()).hasSize(2);
        assertThat(result.totalNet()).isPositive();
        assertThat(payslipRepository.countByEmployee(alice)).isEqualTo(1);
        assertThat(payslipRepository.countByEmployee(bob)).isEqualTo(1);
    }

    @Test
    void failureForOneEmployeeRollsBackTheWholeRun() {
        YearMonth period = YearMonth.of(2026, 2);
        // Bob was already paid for this month -> the run will fail on him
        payslipService.generate(bob, period, BigDecimal.ZERO, BigDecimal.ZERO);

        assertThatThrownBy(() -> payrollRunService.runForDepartment(department.getId(), period))
                .isInstanceOf(DuplicatePayslipException.class);

        // Alice (processed first, alphabetically) must NOT have a payslip: it was rolled back
        assertThat(payslipRepository.existsByEmployeeAndPeriod(alice, period)).isFalse();
        assertThat(payslipRepository.countByEmployee(bob)).isEqualTo(1);
    }

    private Employee employee(String name) {
        Employee employee = new Employee();
        employee.setFullName(name);
        employee.setEmail(name.replace(' ', '.').toLowerCase() + System.nanoTime() + "@example.com");
        employee.setJobTitle("Clerk");
        employee.setBaseSalary(new BigDecimal("5000.00"));
        employee.setHireDate(LocalDate.of(2025, 1, 1));
        employee.setDepartment(department);
        return employee;
    }
}
