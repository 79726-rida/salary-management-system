package com.vistula.payroll.restapi.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.YearMonth;

public record PayslipGenerateRequest(
        @NotNull Long employeeId,
        @NotNull YearMonth period,
        @DecimalMin(value = "0.0", message = "Allowance cannot be negative") BigDecimal allowance,
        @DecimalMin(value = "0.0", message = "Bonus cannot be negative") BigDecimal bonus) {

    public BigDecimal allowanceOrZero() {
        return allowance == null ? BigDecimal.ZERO : allowance;
    }

    public BigDecimal bonusOrZero() {
        return bonus == null ? BigDecimal.ZERO : bonus;
    }
}
