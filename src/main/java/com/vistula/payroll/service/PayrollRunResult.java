package com.vistula.payroll.service;

import com.vistula.payroll.model.Payslip;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

/** Outcome of a successful {@link PayrollRunService#runForDepartment} call. */
public record PayrollRunResult(
        Long departmentId, String departmentName, YearMonth period, List<Payslip> payslips, BigDecimal totalNet) {
}
