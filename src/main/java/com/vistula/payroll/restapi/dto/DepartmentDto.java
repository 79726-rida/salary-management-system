package com.vistula.payroll.restapi.dto;

import com.vistula.payroll.service.DepartmentSummary;

/** JSON shape of a department. Never exposes the entity's lazy {@code employees} collection. */
public record DepartmentDto(Long id, String name, long employeeCount) {
    public static DepartmentDto from(DepartmentSummary summary) {
        return new DepartmentDto(summary.id(), summary.name(), summary.employeeCount());
    }
}
