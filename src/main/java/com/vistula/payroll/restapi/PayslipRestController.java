package com.vistula.payroll.restapi;

import com.vistula.payroll.model.Employee;
import com.vistula.payroll.model.Payslip;
import com.vistula.payroll.repository.EmployeeRepository;
import com.vistula.payroll.restapi.dto.PayslipDto;
import com.vistula.payroll.restapi.dto.PayslipGenerateRequest;
import com.vistula.payroll.service.PayslipService;
import jakarta.validation.Valid;
import java.time.YearMonth;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payslips")
public class PayslipRestController {

    private final PayslipService payslipService;
    private final EmployeeRepository employeeRepository;

    public PayslipRestController(PayslipService payslipService, EmployeeRepository employeeRepository) {
        this.payslipService = payslipService;
        this.employeeRepository = employeeRepository;
    }

    @GetMapping
    public List<PayslipDto> list(@RequestParam(required = false) String period) {
        List<Payslip> payslips = period == null
                ? payslipService.findAll()
                : payslipService.findByPeriod(YearMonth.parse(period));
        return payslips.stream().map(PayslipDto::from).toList();
    }

    @GetMapping("/{id}")
    public PayslipDto get(@PathVariable Long id) {
        return PayslipDto.from(payslipService.findById(id));
    }

    @PostMapping
    public ResponseEntity<PayslipDto> generate(@Valid @RequestBody PayslipGenerateRequest request) {
        Employee employee = employeeRepository.findById(request.employeeId())
                .orElseThrow(() -> new IllegalArgumentException("Employee " + request.employeeId() + " not found"));
        Payslip payslip = payslipService.generate(
                employee, request.period(), request.allowanceOrZero(), request.bonusOrZero());
        return ResponseEntity.status(HttpStatus.CREATED).body(PayslipDto.from(payslip));
    }
}
