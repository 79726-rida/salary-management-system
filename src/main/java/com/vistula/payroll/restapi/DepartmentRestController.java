package com.vistula.payroll.restapi;

import com.vistula.payroll.model.Department;
import com.vistula.payroll.restapi.dto.DepartmentDto;
import com.vistula.payroll.restapi.dto.DepartmentRequest;
import com.vistula.payroll.restapi.dto.EmployeeDto;
import com.vistula.payroll.restapi.dto.PayrollRunDto;
import com.vistula.payroll.restapi.dto.PayrollRunRequest;
import com.vistula.payroll.service.DepartmentService;
import com.vistula.payroll.service.EmployeeService;
import com.vistula.payroll.service.PayrollRunService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller: same services as the MVC {@code DepartmentController}, but
 * returns JSON (serialised by Jackson via {@code @RestController} = {@code @Controller + @ResponseBody}).
 */
@RestController
@RequestMapping("/api/departments")
public class DepartmentRestController {

    private final DepartmentService departmentService;
    private final EmployeeService employeeService;
    private final PayrollRunService payrollRunService;

    public DepartmentRestController(
            DepartmentService departmentService, EmployeeService employeeService, PayrollRunService payrollRunService) {
        this.departmentService = departmentService;
        this.employeeService = employeeService;
        this.payrollRunService = payrollRunService;
    }

    @GetMapping
    public List<DepartmentDto> list() {
        return departmentService.findAllSummaries().stream().map(DepartmentDto::from).toList();
    }

    @GetMapping("/{id}")
    public DepartmentDto get(@PathVariable Long id) {
        return DepartmentDto.from(departmentService.findSummary(id));
    }

    @GetMapping("/{id}/employees")
    public List<EmployeeDto> employees(@PathVariable Long id) {
        return employeeService.findByDepartment(id).stream().map(EmployeeDto::from).toList();
    }

    @PostMapping
    public ResponseEntity<DepartmentDto> create(@Valid @RequestBody DepartmentRequest request) {
        Department saved = departmentService.create(request.name());
        return ResponseEntity.created(URI.create("/api/departments/" + saved.getId()))
                .body(DepartmentDto.from(departmentService.findSummary(saved.getId())));
    }

    @PutMapping("/{id}")
    public DepartmentDto update(@PathVariable Long id, @Valid @RequestBody DepartmentRequest request) {
        departmentService.update(id, request.name());
        return DepartmentDto.from(departmentService.findSummary(id));
    }

    /** Pays every employee of the department for one month, atomically. */
    @PostMapping("/{id}/payroll-runs")
    public ResponseEntity<PayrollRunDto> runPayroll(@PathVariable Long id, @Valid @RequestBody PayrollRunRequest request) {
        PayrollRunDto result = PayrollRunDto.from(payrollRunService.runForDepartment(id, request.period()));
        return ResponseEntity.status(201).body(result);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        departmentService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
