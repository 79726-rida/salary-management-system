package com.vistula.payroll.controller;

import com.vistula.payroll.model.Payslip;
import com.vistula.payroll.service.EmployeeService;
import com.vistula.payroll.service.ResourceNotFoundException;
import com.vistula.payroll.controller.form.PayslipGenerationForm;
import com.vistula.payroll.service.DuplicatePayslipException;
import com.vistula.payroll.service.PayslipService;
import jakarta.validation.Valid;
import java.time.YearMonth;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/payslips")
public class PayslipController {

    private final PayslipService payslipService;
    private final EmployeeService employeeService;

    public PayslipController(PayslipService payslipService, EmployeeService employeeService) {
        this.payslipService = payslipService;
        this.employeeService = employeeService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("payslips", payslipService.findAll());
        return "payslips/list";
    }

    @GetMapping("/new")
    public String newForm(@RequestParam(required = false) Long employeeId, Model model) {
        PayslipGenerationForm form = new PayslipGenerationForm();
        form.setEmployeeId(employeeId);
        form.setPeriod(YearMonth.now().toString());
        model.addAttribute("form", form);
        model.addAttribute("employees", employeeService.findAll());
        return "payslips/form";
    }

    @PostMapping
    public String generate(
            @Valid @ModelAttribute("form") PayslipGenerationForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("employees", employeeService.findAll());
            return "payslips/form";
        }

        try {
            Payslip payslip = payslipService.generate(
                    form.getEmployeeId(), YearMonth.parse(form.getPeriod()), form.getAllowance(), form.getBonus());
            redirectAttributes.addFlashAttribute("message", "Payslip generated.");
            return "redirect:/payslips/" + payslip.getId();
        } catch (ResourceNotFoundException ex) {
            bindingResult.rejectValue("employeeId", "invalid", "Selected employee no longer exists");
            model.addAttribute("employees", employeeService.findAll());
            return "payslips/form";
        } catch (DuplicatePayslipException ex) {
            bindingResult.rejectValue("period", "duplicate", ex.getMessage());
            model.addAttribute("employees", employeeService.findAll());
            return "payslips/form";
        }
    }

    @GetMapping("/{id}")
    public String view(@PathVariable Long id, Model model) {
        model.addAttribute("payslip", payslipService.findById(id));
        return "payslips/view";
    }
}
