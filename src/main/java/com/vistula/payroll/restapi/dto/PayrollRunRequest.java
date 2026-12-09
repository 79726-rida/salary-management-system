package com.vistula.payroll.restapi.dto;

import jakarta.validation.constraints.NotNull;
import java.time.YearMonth;

/** JSON body for POST /api/departments/{id}/payroll-runs. */
public record PayrollRunRequest(@NotNull(message = "Period is required (yyyy-MM)") YearMonth period) {
}
