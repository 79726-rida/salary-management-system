package com.vistula.payroll.restapi;

import com.vistula.payroll.model.Department;
import com.vistula.payroll.restapi.dto.DepartmentCreateRequest;
import com.vistula.payroll.restapi.dto.DepartmentDto;
import com.vistula.payroll.service.DepartmentService;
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

    private final DepartmentService departmentService;

    public DepartmentRestController(DepartmentService departmentService) {
        this.departmentService = departmentService;
    }

    @GetMapping
    public List<DepartmentDto> list() {
        return departmentService.findAllSummaries().stream().map(DepartmentDto::from).toList();
    }

    @GetMapping("/{id}")
    public DepartmentDto get(@PathVariable Long id) {
        return DepartmentDto.from(departmentService.findSummary(id));
    }

    @PostMapping
    public ResponseEntity<DepartmentDto> create(@Valid @RequestBody DepartmentCreateRequest request) {
        Department saved = departmentService.create(request.name());
        return ResponseEntity.status(HttpStatus.CREATED).body(DepartmentDto.from(departmentService.findSummary(saved.getId())));
    }
}
