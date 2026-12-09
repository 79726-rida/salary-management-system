package com.vistula.payroll.restapi.dto;

import com.vistula.payroll.service.PayrollRunResult;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

public record PayrollRunDto(
        Long departmentId, String departmentName, YearMonth period, int payslipCount, BigDecimal totalNet,
        List<PayslipDto> payslips) {

    public static PayrollRunDto from(PayrollRunResult result) {
        return new PayrollRunDto(result.departmentId(), result.departmentName(), result.period(),
                result.payslips().size(), result.totalNet(),
                result.payslips().stream().map(PayslipDto::from).toList());
    }
}
