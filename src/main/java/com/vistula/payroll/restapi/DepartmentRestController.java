package com.vistula.payroll.restapi;

import com.vistula.payroll.model.Department;
import com.vistula.payroll.repository.DepartmentRepository;
import com.vistula.payroll.repository.EmployeeRepository;
import com.vistula.payroll.restapi.dto.DepartmentCreateRequest;
import com.vistula.payroll.restapi.dto.DepartmentDto;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/departments")
public class DepartmentRestController {

    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;

    public DepartmentRestController(DepartmentRepository departmentRepository, EmployeeRepository employeeRepository) {
        this.departmentRepository = departmentRepository;
        this.employeeRepository = employeeRepository;
    }

    @GetMapping
    public List<DepartmentDto> list() {
        return departmentRepository.findAll().stream()
                .map(department -> DepartmentDto.from(department, employeeRepository.countByDepartment(department)))
                .toList();
    }

    @GetMapping("/{id}")
    public DepartmentDto get(@PathVariable Long id) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Department " + id + " not found"));
        return DepartmentDto.from(department, employeeRepository.countByDepartment(department));
    }

    @PostMapping
    public ResponseEntity<DepartmentDto> create(@Valid @RequestBody DepartmentCreateRequest request) {
        Department department = new Department();
        department.setName(request.name());
        Department saved = departmentRepository.save(department);
        return ResponseEntity.status(HttpStatus.CREATED).body(DepartmentDto.from(saved, 0));
    }
}
