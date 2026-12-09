package com.vistula.payroll.service;

import com.vistula.payroll.model.Employee;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Input to {@link EmployeeService#create} / {@link EmployeeService#update}.
 *
 * <p>Both the web form ({@code EmployeeForm}) and the REST request
 * ({@code EmployeeRequest}) are translated into this one command, so the
 * service layer does not depend on how the data arrived (HTML form vs JSON).
 */
public record EmployeeCommand(
        String fullName,
        String email,
        String jobTitle,
        BigDecimal baseSalary,
        Employee.ContractType contractType,
        LocalDate hireDate,
        Long departmentId) {
}
