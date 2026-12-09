package com.vistula.payroll.controller;

import com.vistula.payroll.repository.DepartmentRepository;
import com.vistula.payroll.repository.EmployeeRepository;
import com.vistula.payroll.service.PayslipService;
import java.time.YearMonth;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final PayslipService payslipService;

    public HomeController(
            EmployeeRepository employeeRepository,
            DepartmentRepository departmentRepository,
            PayslipService payslipService) {
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.payslipService = payslipService;
    }

    @GetMapping("/")
    public String home(Model model) {
        YearMonth currentPeriod = YearMonth.now();
        List<com.vistula.payroll.model.Payslip> recent = payslipService.findAll().stream()
                .limit(5)
                .toList();

        model.addAttribute("employeeCount", employeeRepository.count());
        model.addAttribute("departmentCount", departmentRepository.count());
        model.addAttribute("currentPeriod", currentPeriod);
        model.addAttribute("currentPeriodTotal", payslipService.totalNetPayrollFor(currentPeriod));
        model.addAttribute("recentPayslips", recent);
        return "home";
    }
}
