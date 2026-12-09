package com.vistula.payroll.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.vistula.payroll.model.Employee;
import com.vistula.payroll.model.Payslip;
import com.vistula.payroll.repository.PayslipRepository;
import java.math.BigDecimal;
import java.time.YearMonth;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PayslipServiceTest {

    private PayslipRepository payslipRepository;
    private PayslipService payslipService;
    private Employee employee;

    @BeforeEach
    void setUp() {
        payslipRepository = mock(PayslipRepository.class);
        payslipService = new PayslipService(payslipRepository, new PayrollCalculator(), mock(EmployeeService.class));

        employee = new Employee();
        employee.setId(1L);
        employee.setFullName("Test Employee");
        employee.setBaseSalary(new BigDecimal("5000.00"));
    }

    @Test
    void generateComputesBreakdownAndSavesIt() {
        YearMonth period = YearMonth.of(2026, 12);
        when(payslipRepository.existsByEmployeeAndPeriod(employee, period)).thenReturn(false);
        when(payslipRepository.save(any(Payslip.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Payslip result = payslipService.generate(employee, period, new BigDecimal("200.00"), BigDecimal.ZERO);

        assertThat(result.getEmployee()).isEqualTo(employee);
        assertThat(result.getPeriod()).isEqualTo(period);
        assertThat(result.getGrossSalary()).isEqualByComparingTo("5200.00");
        assertThat(result.getNetSalary()).isLessThan(result.getGrossSalary());
        verify(payslipRepository).save(any(Payslip.class));
    }

    @Test
    void generateRejectsASecondPayslipForTheSameEmployeeAndPeriod() {
        YearMonth period = YearMonth.of(2026, 12);
        when(payslipRepository.existsByEmployeeAndPeriod(employee, period)).thenReturn(true);

        assertThatThrownBy(() -> payslipService.generate(employee, period, BigDecimal.ZERO, BigDecimal.ZERO))
                .isInstanceOf(DuplicatePayslipException.class)
                .hasMessageContaining("2026-12");
    }
}
