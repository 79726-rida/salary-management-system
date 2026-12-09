package com.vistula.payroll.controller;

import com.vistula.payroll.service.DepartmentService;
import com.vistula.payroll.service.EmployeeService;
import com.vistula.payroll.service.PayslipService;
import java.time.YearMonth;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final EmployeeService employeeService;
    private final DepartmentService departmentService;
    private final PayslipService payslipService;

    public HomeController(
            EmployeeService employeeService,
            DepartmentService departmentService,
            PayslipService payslipService) {
        this.employeeService = employeeService;
        this.departmentService = departmentService;
        this.payslipService = payslipService;
    }

    @GetMapping("/")
    public String home(Model model) {
        YearMonth currentPeriod = YearMonth.now();
        model.addAttribute("employeeCount", employeeService.count());
        model.addAttribute("departmentCount", departmentService.count());
        model.addAttribute("currentPeriod", currentPeriod);
        model.addAttribute("currentPeriodTotal", payslipService.totalNetPayrollFor(currentPeriod));
        model.addAttribute("recentPayslips", payslipService.findRecent(5));
        return "home";
    }
}
