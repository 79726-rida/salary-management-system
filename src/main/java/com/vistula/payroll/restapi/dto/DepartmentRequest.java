package com.vistula.payroll.restapi.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** JSON body for POST and PUT /api/departments. */
public record DepartmentRequest(
        @NotBlank(message = "Department name is required")
        @Size(max = 80, message = "Department name must be at most 80 characters") String name) {
}
