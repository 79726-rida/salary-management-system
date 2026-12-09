package com.vistula.payroll.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PayrollCalculatorTest {

    private final PayrollCalculator calculator = new PayrollCalculator();

    @Test
    void appliesOnlyTheLowerTaxBracketWhenTaxBaseIsBelowThreshold() {
        // base 5000, no allowance/bonus -> gross 5000
        // socialInsurance = 5000 * 0.1371 = 685.50
        // taxBase = 5000 - 685.50 = 4314.50 (below the 10,000 threshold)
        // healthInsurance = 4314.50 * 0.09 = 388.305 -> rounds to 388.31 (HALF_UP)
        // incomeTax = 4314.50 * 0.12 = 517.74
        PayrollBreakdown result = calculator.calculate(
                new BigDecimal("5000.00"), BigDecimal.ZERO, BigDecimal.ZERO);

        assertThat(result.grossSalary()).isEqualByComparingTo("5000.00");
        assertThat(result.socialInsurance()).isEqualByComparingTo("685.50");
        assertThat(result.healthInsurance()).isEqualByComparingTo("388.31");
        assertThat(result.incomeTax()).isEqualByComparingTo("517.74");
        assertThat(result.netSalary()).isEqualByComparingTo("3408.45");
    }

    @Test
    void appliesTheHigherTaxBracketOnlyToTheAmountAboveThreshold() {
        // base 15000 -> gross 15000
        // socialInsurance = 15000 * 0.1371 = 2056.50
        // taxBase = 15000 - 2056.50 = 12943.50 (above the 10,000 threshold)
        // healthInsurance = 12943.50 * 0.09 = 1164.915 -> rounds to 1164.92 (HALF_UP)
        // incomeTax = 10000*0.12 + (12943.50-10000)*0.32 = 1200.00 + 941.92 = 2141.92
        PayrollBreakdown result = calculator.calculate(
                new BigDecimal("15000.00"), BigDecimal.ZERO, BigDecimal.ZERO);

        assertThat(result.socialInsurance()).isEqualByComparingTo("2056.50");
        assertThat(result.healthInsurance()).isEqualByComparingTo("1164.92");
        assertThat(result.incomeTax()).isEqualByComparingTo("2141.92");
        assertThat(result.netSalary()).isEqualByComparingTo("9636.66");
    }

    @Test
    void allowanceAndBonusAreIncludedInGrossBeforeDeductions() {
        PayrollBreakdown withExtras = calculator.calculate(
                new BigDecimal("5000.00"), new BigDecimal("500.00"), new BigDecimal("1000.00"));
        PayrollBreakdown baseline = calculator.calculate(
                new BigDecimal("5000.00"), BigDecimal.ZERO, BigDecimal.ZERO);

        assertThat(withExtras.grossSalary()).isEqualByComparingTo("6500.00");
        assertThat(withExtras.allowance()).isEqualByComparingTo("500.00");
        assertThat(withExtras.bonus()).isEqualByComparingTo("1000.00");
        // more gross means more of every deduction, and a strictly higher net salary
        assertThat(withExtras.socialInsurance()).isGreaterThan(baseline.socialInsurance());
        assertThat(withExtras.netSalary()).isGreaterThan(baseline.netSalary());
    }

    @Test
    void netSalaryNeverExceedsGrossSalary() {
        PayrollBreakdown result = calculator.calculate(
                new BigDecimal("20000.00"), new BigDecimal("2000.00"), new BigDecimal("5000.00"));

        assertThat(result.netSalary()).isLessThan(result.grossSalary());
    }
}
