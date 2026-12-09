package com.vistula.payroll.restapi.dto;

import com.vistula.payroll.model.Department;

public record DepartmentDto(Long id, String name, long employeeCount) {
    public static DepartmentDto from(Department department, long employeeCount) {
        return new DepartmentDto(department.getId(), department.getName(), employeeCount);
    }
}
