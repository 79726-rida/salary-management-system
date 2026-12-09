package com.vistula.payroll.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Component;

/**
 * Turns base salary + allowance + bonus into a full payslip breakdown.
 *
 * <p>The contribution rates and the two-bracket progressive income tax
 * below are a deliberately simplified model of the Polish payroll
 * structure (social insurance -&gt; health insurance -&gt; progressive PIT,
 * each computed on the previous step's remainder) for demonstration
 * purposes. They are not legal or tax advice and should not be used for
 * real payroll.
 */
@Component
public class PayrollCalculator {

    /** Combined employee-side social insurance rate (pension + disability + sickness). */
    public static final BigDecimal SOCIAL_INSURANCE_RATE = new BigDecimal("0.1371");

    /** Health insurance rate, applied to gross salary minus social insurance. */
    public static final BigDecimal HEALTH_INSURANCE_RATE = new BigDecimal("0.09");

    /** Monthly equivalent of the lower income-tax bracket's upper bound. */
    public static final BigDecimal TAX_BRACKET_THRESHOLD = new BigDecimal("10000.00");

    public static final BigDecimal LOWER_TAX_RATE = new BigDecimal("0.12");
    public static final BigDecimal HIGHER_TAX_RATE = new BigDecimal("0.32");

    private static final int SCALE = 2;

    public PayrollBreakdown calculate(BigDecimal baseSalary, BigDecimal allowance, BigDecimal bonus) {
        BigDecimal gross = round(baseSalary.add(allowance).add(bonus));

        BigDecimal socialInsurance = round(gross.multiply(SOCIAL_INSURANCE_RATE));
        BigDecimal taxBase = round(gross.subtract(socialInsurance));

        BigDecimal healthInsurance = round(taxBase.multiply(HEALTH_INSURANCE_RATE));
        BigDecimal incomeTax = round(progressiveIncomeTax(taxBase));

        BigDecimal net = gross.subtract(socialInsurance).subtract(healthInsurance).subtract(incomeTax);

        return new PayrollBreakdown(
                round(baseSalary),
                round(allowance),
                round(bonus),
                gross,
                socialInsurance,
                healthInsurance,
                incomeTax,
                round(net));
    }

    private BigDecimal progressiveIncomeTax(BigDecimal taxBase) {
        if (taxBase.compareTo(TAX_BRACKET_THRESHOLD) <= 0) {
            return taxBase.multiply(LOWER_TAX_RATE);
        }
        BigDecimal lowerPortionTax = TAX_BRACKET_THRESHOLD.multiply(LOWER_TAX_RATE);
        BigDecimal upperPortion = taxBase.subtract(TAX_BRACKET_THRESHOLD);
        BigDecimal upperPortionTax = upperPortion.multiply(HIGHER_TAX_RATE);
        return lowerPortionTax.add(upperPortionTax);
    }

    private BigDecimal round(BigDecimal value) {
        return value.setScale(SCALE, RoundingMode.HALF_UP);
    }
}
