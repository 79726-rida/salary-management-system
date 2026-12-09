package com.vistula.payroll.restapi.dto;

import com.vistula.payroll.model.Employee;
import java.math.BigDecimal;
import java.time.LocalDate;

public record EmployeeDto(
        Long id,
        String fullName,
        String email,
        String jobTitle,
        BigDecimal baseSalary,
        String contractType,
        LocalDate hireDate,
        Long departmentId,
        String departmentName) {

    public static EmployeeDto from(Employee employee) {
        return new EmployeeDto(
                employee.getId(),
                employee.getFullName(),
                employee.getEmail(),
                employee.getJobTitle(),
                employee.getBaseSalary(),
                employee.getContractType().name(),
                employee.getHireDate(),
                employee.getDepartment() != null ? employee.getDepartment().getId() : null,
                employee.getDepartment() != null ? employee.getDepartment().getName() : null);
    }
}
