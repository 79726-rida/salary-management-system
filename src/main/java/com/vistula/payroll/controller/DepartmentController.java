package com.vistula.payroll.controller;

import com.vistula.payroll.controller.form.DepartmentForm;
import com.vistula.payroll.service.BusinessRuleException;
import com.vistula.payroll.service.DepartmentService;
import com.vistula.payroll.service.EmployeeService;
import jakarta.validation.Valid;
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
@RequestMapping("/departments")
public class DepartmentController {

    private final DepartmentService departmentService;
    private final EmployeeService employeeService;

    public DepartmentController(DepartmentService departmentService, EmployeeService employeeService) {
        this.departmentService = departmentService;
        this.employeeService = employeeService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("departments", departmentService.findAllSummaries());
        return "departments/list";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("department", departmentService.findSummary(id));
        model.addAttribute("employees", employeeService.findByDepartment(id));
        return "departments/detail";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("department", new DepartmentForm());
        return "departments/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("department", DepartmentForm.from(departmentService.findById(id)));
        return "departments/form";
    }

    @PostMapping
    public String save(
            @Valid @ModelAttribute("department") DepartmentForm department,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return "departments/form";
        }
        try {
            if (department.isNew()) {
                departmentService.create(department.getName());
            } else {
                departmentService.update(department.getId(), department.getName());
            }
        } catch (BusinessRuleException ex) {
            bindingResult.rejectValue("name", "duplicate", ex.getMessage());
            return "departments/form";
        }
        redirectAttributes.addFlashAttribute("message", "Department saved.");
        return "redirect:/departments";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            departmentService.delete(id);
            redirectAttributes.addFlashAttribute("message", "Department deleted.");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/departments";
    }
}
