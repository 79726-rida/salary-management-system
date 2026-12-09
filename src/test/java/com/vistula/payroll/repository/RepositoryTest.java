package com.vistula.payroll.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.vistula.payroll.model.Department;
import com.vistula.payroll.model.Employee;
import com.vistula.payroll.model.Payslip;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

/**
 * Repository slice test: only JPA + an in-memory DB are started. Each test runs in a
 * transaction that is rolled back afterwards, so tests don't see each other's data.
 */
@DataJpaTest
class RepositoryTest {

    @Autowired
    private DepartmentRepository departmentRepository;
    @Autowired
    private EmployeeRepository employeeRepository;
    @Autowired
    private PayslipRepository payslipRepository;

    @Test
    void derivedQueriesCountAndFilterByDepartment() {
        Department dept = department("Repo Dept");
        employeeRepository.save(employee("Zoe", "zoe@example.com", dept));
        employeeRepository.save(employee("Adam", "adam@example.com", dept));

        assertThat(employeeRepository.countByDepartment(dept)).isEqualTo(2);
        assertThat(employeeRepository.findByDepartmentOrderByFullNameAsc(dept))
                .extracting(Employee::getFullName).containsExactly("Adam", "Zoe");
        assertThat(employeeRepository.existsByEmailIgnoreCase("ZOE@EXAMPLE.COM")).isTrue();
    }

    @Test
    void uniqueConstraintRejectsSecondPayslipForSameMonth() {
        Employee emp = employeeRepository.save(employee("Ola", "ola@example.com", department("Repo Dept 2")));
        payslipRepository.saveAndFlush(payslip(emp, YearMonth.of(2026, 5)));

        assertThatThrownBy(() -> payslipRepository.saveAndFlush(payslip(emp, YearMonth.of(2026, 5))))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private Department department(String name) {
        Department d = new Department();
        d.setName(name);
        return departmentRepository.save(d);
    }

    private Employee employee(String name, String email, Department dept) {
        Employee e = new Employee();
        e.setFullName(name);
        e.setEmail(email);
        e.setJobTitle("Dev");
        e.setBaseSalary(new BigDecimal("5000"));
        e.setHireDate(LocalDate.of(2025, 1, 1));
        e.setDepartment(dept);
        return e;
    }

    private Payslip payslip(Employee emp, YearMonth period) {
        Payslip p = new Payslip();
        p.setEmployee(emp);
        p.setPeriod(period);
        BigDecimal v = new BigDecimal("1000.00");
        p.setBaseSalary(v);
        p.setGrossSalary(v);
        p.setSocialInsurance(v);
        p.setHealthInsurance(v);
        p.setIncomeTax(v);
        p.setNetSalary(v);
        return p;
    }
}
