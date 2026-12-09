package com.vistula.payroll.service;

import com.vistula.payroll.model.Employee;
import com.vistula.payroll.model.Payslip;
import com.vistula.payroll.repository.PayslipRepository;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PayslipService {

    private final PayslipRepository payslipRepository;
    private final PayrollCalculator payrollCalculator;

    public PayslipService(PayslipRepository payslipRepository, PayrollCalculator payrollCalculator) {
        this.payslipRepository = payslipRepository;
        this.payrollCalculator = payrollCalculator;
    }

    @Transactional
    public Payslip generate(Employee employee, YearMonth period, BigDecimal allowance, BigDecimal bonus) {
        if (payslipRepository.existsByEmployeeAndPeriod(employee, period)) {
            throw new DuplicatePayslipException(
                    "A payslip for " + employee.getFullName() + " in " + period + " already exists.");
        }

        PayrollBreakdown breakdown = payrollCalculator.calculate(employee.getBaseSalary(), allowance, bonus);

        Payslip payslip = new Payslip();
        payslip.setEmployee(employee);
        payslip.setPeriod(period);
        payslip.setAllowance(breakdown.allowance());
        payslip.setBonus(breakdown.bonus());
        payslip.setBaseSalary(breakdown.baseSalary());
        payslip.setGrossSalary(breakdown.grossSalary());
        payslip.setSocialInsurance(breakdown.socialInsurance());
        payslip.setHealthInsurance(breakdown.healthInsurance());
        payslip.setIncomeTax(breakdown.incomeTax());
        payslip.setNetSalary(breakdown.netSalary());

        return payslipRepository.save(payslip);
    }

    public List<Payslip> findAll() {
        return payslipRepository.findAllByOrderByPeriodDescGeneratedAtDesc();
    }

    public List<Payslip> findByPeriod(YearMonth period) {
        return payslipRepository.findByPeriodOrderByEmployee_FullNameAsc(period);
    }

    public Payslip findById(Long id) {
        return payslipRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Payslip " + id + " not found"));
    }

    public BigDecimal totalNetPayrollFor(YearMonth period) {
        return findByPeriod(period).stream()
                .map(Payslip::getNetSalary)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
