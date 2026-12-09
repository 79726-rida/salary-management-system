package com.vistula.payroll.service;

import java.math.BigDecimal;

/**
 * Immutable result of {@link PayrollCalculator#calculate}: every line item
 * that a {@code Payslip} needs to store.
 */
public record PayrollBreakdown(
        BigDecimal baseSalary,
        BigDecimal allowance,
        BigDecimal bonus,
        BigDecimal grossSalary,
        BigDecimal socialInsurance,
        BigDecimal healthInsurance,
        BigDecimal incomeTax,
        BigDecimal netSalary) {
}
