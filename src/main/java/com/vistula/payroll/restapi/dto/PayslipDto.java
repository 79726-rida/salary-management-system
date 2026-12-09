package com.vistula.payroll.restapi.dto;

import com.vistula.payroll.model.Payslip;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;

public record PayslipDto(
        Long id,
        Long employeeId,
        String employeeName,
        YearMonth period,
        BigDecimal baseSalary,
        BigDecimal allowance,
        BigDecimal bonus,
        BigDecimal grossSalary,
        BigDecimal socialInsurance,
        BigDecimal healthInsurance,
        BigDecimal incomeTax,
        BigDecimal netSalary,
        LocalDateTime generatedAt) {

    public static PayslipDto from(Payslip payslip) {
        return new PayslipDto(
                payslip.getId(),
                payslip.getEmployee().getId(),
                payslip.getEmployee().getFullName(),
                payslip.getPeriod(),
                payslip.getBaseSalary(),
                payslip.getAllowance(),
                payslip.getBonus(),
                payslip.getGrossSalary(),
                payslip.getSocialInsurance(),
                payslip.getHealthInsurance(),
                payslip.getIncomeTax(),
                payslip.getNetSalary(),
                payslip.getGeneratedAt());
    }
}
