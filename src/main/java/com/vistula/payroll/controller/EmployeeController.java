package com.vistula.payroll.controller;

import com.vistula.payroll.model.Employee;
import com.vistula.payroll.service.BusinessRuleException;
import com.vistula.payroll.service.DepartmentService;
import com.vistula.payroll.service.EmployeeCommand;
import com.vistula.payroll.service.EmployeeService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/employees")
public class EmployeeController {

    private final EmployeeService employeeService;
    private final DepartmentService departmentService;

    public EmployeeController(EmployeeService employeeService, DepartmentService departmentService) {
        this.employeeService = employeeService;
        this.departmentService = departmentService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("employees", employeeService.findAll());
        return "employees/list";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        Employee employee = new Employee();
        employee.setHireDate(LocalDate.now());
        model.addAttribute("employee", employee);
        addReferenceData(model);
        return "employees/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Employee employee = employeeService.findById(id);
        employee.setDepartmentId(employee.getDepartment() != null ? employee.getDepartment().getId() : null);
        model.addAttribute("employee", employee);
        addReferenceData(model);
        return "employees/form";
    }

    @PostMapping
    public String save(
            @Valid @ModelAttribute Employee employee,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            addReferenceData(model);
            return "employees/form";
        }
        EmployeeCommand command = new EmployeeCommand(
                employee.getFullName(), employee.getEmail(), employee.getJobTitle(), employee.getBaseSalary(),
                employee.getContractType(), employee.getHireDate(), employee.getDepartmentId());
        try {
            if (employee.getId() == null) {
                employeeService.create(command);
            } else {
                employeeService.update(employee.getId(), command);
            }
        } catch (BusinessRuleException ex) {
            bindingResult.rejectValue("email", "duplicate", ex.getMessage());
            addReferenceData(model);
            return "employees/form";
        }
        redirectAttributes.addFlashAttribute("message", "Employee saved.");
        return "redirect:/employees";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            employeeService.delete(id);
            redirectAttributes.addFlashAttribute("message", "Employee deleted.");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/employees";
    }

    private void addReferenceData(Model model) {
        model.addAttribute("departments", departmentService.findAll());
        model.addAttribute("contractTypes", Employee.ContractType.values());
    }
}
