package com.vistula.payroll.restapi;

import com.vistula.payroll.model.Employee;
import com.vistula.payroll.repository.DepartmentRepository;
import com.vistula.payroll.repository.EmployeeRepository;
import com.vistula.payroll.restapi.dto.EmployeeCreateRequest;
import com.vistula.payroll.restapi.dto.EmployeeDto;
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

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;

    public EmployeeRestController(EmployeeRepository employeeRepository, DepartmentRepository departmentRepository) {
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
    }

    @GetMapping
    public List<EmployeeDto> list() {
        return employeeRepository.findAll().stream().map(EmployeeDto::from).toList();
    }

    @GetMapping("/{id}")
    public EmployeeDto get(@PathVariable Long id) {
        return EmployeeDto.from(employeeRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Employee " + id + " not found")));
    }

    @PostMapping
    public ResponseEntity<EmployeeDto> create(@Valid @RequestBody EmployeeCreateRequest request) {
        Employee employee = new Employee();
        employee.setFullName(request.fullName());
        employee.setEmail(request.email());
        employee.setJobTitle(request.jobTitle());
        employee.setBaseSalary(request.baseSalary());
        employee.setHireDate(request.hireDate());
        if (request.contractType() != null) {
            employee.setContractType(Employee.ContractType.valueOf(request.contractType()));
        }
        if (request.departmentId() != null) {
            employee.setDepartment(departmentRepository.findById(request.departmentId())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Department " + request.departmentId() + " not found")));
        }
        Employee saved = employeeRepository.save(employee);
        return ResponseEntity.status(HttpStatus.CREATED).body(EmployeeDto.from(saved));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        employeeRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
