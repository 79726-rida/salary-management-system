package com.vistula.payroll.restapi;

import com.vistula.payroll.model.Employee;
import com.vistula.payroll.restapi.dto.EmployeeCreateRequest;
import com.vistula.payroll.restapi.dto.EmployeeDto;
import com.vistula.payroll.service.EmployeeCommand;
import com.vistula.payroll.service.EmployeeService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/employees")
public class EmployeeRestController {

    private final EmployeeService employeeService;

    public EmployeeRestController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @GetMapping
    public List<EmployeeDto> list() {
        return employeeService.findAll().stream().map(EmployeeDto::from).toList();
    }

    @GetMapping("/{id}")
    public EmployeeDto get(@PathVariable Long id) {
        return EmployeeDto.from(employeeService.findById(id));
    }

    @PostMapping
    public ResponseEntity<EmployeeDto> create(@Valid @RequestBody EmployeeCreateRequest request) {
        EmployeeCommand command = new EmployeeCommand(
                request.fullName(), request.email(), request.jobTitle(), request.baseSalary(),
                request.contractType() == null ? null : Employee.ContractType.valueOf(request.contractType()),
                request.hireDate(), request.departmentId());
        Employee saved = employeeService.create(command);
        return ResponseEntity.status(HttpStatus.CREATED).body(EmployeeDto.from(saved));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        employeeService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
