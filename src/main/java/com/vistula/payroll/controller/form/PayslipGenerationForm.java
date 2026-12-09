package com.vistula.payroll.controller.form;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;

/** Backing bean for the "generate a payslip" form (not a JPA entity). */
public class PayslipGenerationForm {

    @NotNull(message = "Select an employee")
    private Long employeeId;

    @NotBlank(message = "Period is required")
    @Pattern(regexp = "\\d{4}-\\d{2}", message = "Period must be in yyyy-MM format")
    private String period;

    @NotNull
    @DecimalMin(value = "0.0", message = "Allowance cannot be negative")
    private BigDecimal allowance = BigDecimal.ZERO;

    @NotNull
    @DecimalMin(value = "0.0", message = "Bonus cannot be negative")
    private BigDecimal bonus = BigDecimal.ZERO;

    public Long getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(Long employeeId) {
        this.employeeId = employeeId;
    }

    public String getPeriod() {
        return period;
    }

    public void setPeriod(String period) {
        this.period = period;
    }

    public BigDecimal getAllowance() {
        return allowance;
    }

    public void setAllowance(BigDecimal allowance) {
        this.allowance = allowance;
    }

    public BigDecimal getBonus() {
        return bonus;
    }

    public void setBonus(BigDecimal bonus) {
        this.bonus = bonus;
    }
}
