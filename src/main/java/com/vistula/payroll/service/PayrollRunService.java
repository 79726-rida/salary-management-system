package com.vistula.payroll.service;

import com.vistula.payroll.model.Department;
import com.vistula.payroll.model.Employee;
import com.vistula.payroll.model.Payslip;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Generates payslips for every employee of a department in <b>one transaction</b>.
 *
 * <p>If any single payslip fails (e.g. one employee was already paid for that
 * month) the exception propagates out of this {@code @Transactional} method,
 * Spring rolls the whole transaction back, and <i>no</i> payslip of the run is
 * saved. Without the transaction the first N employees would be paid and the
 * rest not — a half-finished payroll.
 */
@Service
public class PayrollRunService {

    private final DepartmentService departmentService;
    private final EmployeeService employeeService;
    private final PayslipService payslipService;

    public PayrollRunService(
            DepartmentService departmentService, EmployeeService employeeService, PayslipService payslipService) {
        this.departmentService = departmentService;
        this.employeeService = employeeService;
        this.payslipService = payslipService;
    }

    @Transactional
    public PayrollRunResult runForDepartment(Long departmentId, YearMonth period) {
        Department department = departmentService.findById(departmentId);
        List<Employee> employees = employeeService.findByDepartment(departmentId);
        if (employees.isEmpty()) {
            throw new BusinessRuleException("Department '" + department.getName() + "' has no employees to pay.");
        }
        List<Payslip> payslips = new ArrayList<>();
        for (Employee employee : employees) {
            // PayslipService.generate joins this transaction (propagation REQUIRED)
            payslips.add(payslipService.generate(employee, period, BigDecimal.ZERO, BigDecimal.ZERO));
        }
        BigDecimal totalNet = payslips.stream().map(Payslip::getNetSalary).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new PayrollRunResult(department.getId(), department.getName(), period, payslips, totalNet);
    }
}
