package com.vistula.payroll.controller;

import com.vistula.payroll.controller.form.EmployeeForm;
import com.vistula.payroll.model.Employee;
import com.vistula.payroll.service.BusinessRuleException;
import com.vistula.payroll.service.DepartmentService;
import com.vistula.payroll.service.EmployeeService;
import com.vistula.payroll.service.PayslipService;
import com.vistula.payroll.service.ResourceNotFoundException;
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

/**
 * MVC controller: translates HTTP (form posts, path variables) into service
 * calls and picks a Thymeleaf view. It holds no business rules itself.
 */
@Controller
@RequestMapping("/employees")
public class EmployeeController {

    private final EmployeeService employeeService;
    private final DepartmentService departmentService;
    private final PayslipService payslipService;

    public EmployeeController(
            EmployeeService employeeService, DepartmentService departmentService, PayslipService payslipService) {
        this.employeeService = employeeService;
        this.departmentService = departmentService;
        this.payslipService = payslipService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("employees", employeeService.findAll());
        return "employees/list";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("employee", employeeService.findById(id));
        model.addAttribute("payslips", payslipService.findByEmployee(id));
        return "employees/detail";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        EmployeeForm form = new EmployeeForm();
        form.setHireDate(LocalDate.now());
        model.addAttribute("employee", form);
        addReferenceData(model);
        return "employees/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("employee", EmployeeForm.from(employeeService.findById(id)));
        addReferenceData(model);
        return "employees/form";
    }

    @PostMapping
    public String save(
            @Valid @ModelAttribute("employee") EmployeeForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        // 1. syntactic validation (Bean Validation on the form DTO)
        if (bindingResult.hasErrors()) {
            addReferenceData(model);
            return "employees/form";
        }
        // 2. business validation (service layer) - surfaced as a field error
        try {
            if (form.isNew()) {
                employeeService.create(form.toCommand());
            } else {
                employeeService.update(form.getId(), form.toCommand());
            }
        } catch (BusinessRuleException ex) {
            bindingResult.rejectValue("email", "duplicate", ex.getMessage());
            addReferenceData(model);
            return "employees/form";
        } catch (ResourceNotFoundException ex) {
            bindingResult.rejectValue("departmentId", "invalid", ex.getMessage());
            addReferenceData(model);
            return "employees/form";
        }
        // 3. Post/Redirect/Get: a browser refresh will not resubmit the form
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
