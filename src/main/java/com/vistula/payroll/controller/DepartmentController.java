package com.vistula.payroll.controller;

import com.vistula.payroll.model.Department;
import com.vistula.payroll.repository.DepartmentRepository;
import com.vistula.payroll.repository.EmployeeRepository;
import com.vistula.payroll.restapi.dto.DepartmentDto;
import jakarta.validation.Valid;
import java.util.List;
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

    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;

    public DepartmentController(DepartmentRepository departmentRepository, EmployeeRepository employeeRepository) {
        this.departmentRepository = departmentRepository;
        this.employeeRepository = employeeRepository;
    }

    @GetMapping
    public String list(Model model) {
        List<DepartmentDto> departments = departmentRepository.findAll().stream()
                .map(department -> DepartmentDto.from(department, employeeRepository.countByDepartment(department)))
                .toList();
        model.addAttribute("departments", departments);
        return "departments/list";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("department", new Department());
        return "departments/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Department " + id + " not found"));
        model.addAttribute("department", department);
        return "departments/form";
    }

    @PostMapping
    public String save(
            @Valid @ModelAttribute Department department,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return "departments/form";
        }
        departmentRepository.save(department);
        redirectAttributes.addFlashAttribute("message", "Department saved.");
        return "redirect:/departments";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        departmentRepository.deleteById(id);
        redirectAttributes.addFlashAttribute("message", "Department deleted.");
        return "redirect:/departments";
    }
}
