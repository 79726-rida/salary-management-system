package com.vistula.payroll.restapi.dto;

import com.vistula.payroll.model.Employee;
import com.vistula.payroll.service.EmployeeCommand;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * JSON request body for creating (POST) or replacing (PUT) an employee. A DTO, separate from the entity:
 * clients cannot set {@code id} and refer to a department by id only.
 * {@code contractType} is an enum, so an unknown value is rejected by Jackson with 400.
 */
public record EmployeeRequest(
        @NotBlank(message = "Full name is required") @Size(max = 120) String fullName,
        @NotBlank(message = "Email is required") @Email(message = "Email must be a valid address") @Size(max = 160) String email,
        @NotBlank(message = "Job title is required") @Size(max = 120) String jobTitle,
        @NotNull(message = "Base salary is required")
        @DecimalMin(value = "0.0", inclusive = false, message = "Base salary must be positive") BigDecimal baseSalary,
        Employee.ContractType contractType,
        @NotNull(message = "Hire date is required")
        @PastOrPresent(message = "Hire date cannot be in the future") LocalDate hireDate,
        Long departmentId) {

    public EmployeeCommand toCommand() {
        return new EmployeeCommand(fullName, email, jobTitle, baseSalary, contractType, hireDate, departmentId);
    }
}
