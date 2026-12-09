package com.vistula.payroll.restapi;

import com.vistula.payroll.model.Employee;
import com.vistula.payroll.restapi.dto.EmployeeDto;
import com.vistula.payroll.restapi.dto.EmployeeRequest;
import com.vistula.payroll.restapi.dto.PageResponse;
import com.vistula.payroll.restapi.dto.PayslipDto;
import com.vistula.payroll.service.EmployeeService;
import com.vistula.payroll.service.PayslipService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/employees")
public class EmployeeRestController {

    private final EmployeeService employeeService;
    private final PayslipService payslipService;

    public EmployeeRestController(EmployeeService employeeService, PayslipService payslipService) {
        this.employeeService = employeeService;
        this.payslipService = payslipService;
    }

    /** Paginated: {@code GET /api/employees?page=0&size=10&sort=baseSalary,desc}. */
    @GetMapping
    public PageResponse<EmployeeDto> list(@PageableDefault(size = 20, sort = "fullName", direction = Sort.Direction.ASC)
                                          Pageable pageable) {
        return PageResponse.from(employeeService.findAll(pageable), EmployeeDto::from);
    }

    @GetMapping("/{id}")
    public EmployeeDto get(@PathVariable Long id) {
        return EmployeeDto.from(employeeService.findById(id));
    }

    @GetMapping("/{id}/payslips")
    public List<PayslipDto> payslips(@PathVariable Long id) {
        return payslipService.findByEmployee(id).stream().map(PayslipDto::from).toList();
    }

    @PostMapping
    public ResponseEntity<EmployeeDto> create(@Valid @RequestBody EmployeeRequest request) {
        Employee saved = employeeService.create(request.toCommand());
        return ResponseEntity.created(URI.create("/api/employees/" + saved.getId())).body(EmployeeDto.from(saved));
    }

    @PutMapping("/{id}")
    public EmployeeDto update(@PathVariable Long id, @Valid @RequestBody EmployeeRequest request) {
        return EmployeeDto.from(employeeService.update(id, request.toCommand()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        employeeService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
