package com.vistula.payroll.restapi.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

public record EmployeeCreateRequest(
        @NotBlank(message = "Full name is required") String fullName,
        @NotBlank(message = "Email is required") @Email String email,
        @NotBlank(message = "Job title is required") String jobTitle,
        @NotNull @DecimalMin(value = "0.0", inclusive = false) BigDecimal baseSalary,
        String contractType,
        @NotNull LocalDate hireDate,
        Long departmentId) {
}
