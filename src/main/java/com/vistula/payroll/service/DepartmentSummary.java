package com.vistula.payroll.service;

/** Read model returned by {@link DepartmentService}: a department plus its head-count. */
public record DepartmentSummary(Long id, String name, long employeeCount) {
}
