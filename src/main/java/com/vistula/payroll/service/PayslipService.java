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
@Transactional(readOnly = true)
public class PayslipService {

    private final PayslipRepository payslipRepository;
    private final PayrollCalculator payrollCalculator;
    private final EmployeeService employeeService;

    public PayslipService(
            PayslipRepository payslipRepository,
            PayrollCalculator payrollCalculator,
            EmployeeService employeeService) {
        this.payslipRepository = payslipRepository;
        this.payrollCalculator = payrollCalculator;
        this.employeeService = employeeService;
    }

    /** Looks the employee up first (404 if missing), then generates. */
    @Transactional
    public Payslip generate(Long employeeId, YearMonth period, BigDecimal allowance, BigDecimal bonus) {
        return generate(employeeService.findById(employeeId), period, allowance, bonus);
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

    public List<Payslip> findRecent(int limit) {
        return findAll().stream().limit(limit).toList();
    }

    public List<Payslip> findByPeriod(YearMonth period) {
        return payslipRepository.findByPeriodOrderByEmployee_FullNameAsc(period);
    }

    public List<Payslip> findByEmployee(Long employeeId) {
        return payslipRepository.findByEmployeeOrderByPeriodDesc(employeeService.findById(employeeId));
    }

    public Payslip findById(Long id) {
        return payslipRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payslip", id));
    }

    public BigDecimal totalNetPayrollFor(YearMonth period) {
        return findByPeriod(period).stream()
                .map(Payslip::getNetSalary)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
