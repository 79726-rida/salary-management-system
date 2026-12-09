package com.vistula.payroll.service;

import com.vistula.payroll.model.Department;
import com.vistula.payroll.repository.DepartmentRepository;
import com.vistula.payroll.repository.EmployeeRepository;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business logic for departments. Controllers (MVC and REST) talk only to
 * this class, never to the repositories directly.
 *
 * <p>Class-level {@code @Transactional(readOnly = true)} makes every read run
 * in a read-only transaction; write methods override it with a normal
 * read-write transaction.
 */
@Service
@Transactional(readOnly = true)
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;

    public DepartmentService(DepartmentRepository departmentRepository, EmployeeRepository employeeRepository) {
        this.departmentRepository = departmentRepository;
        this.employeeRepository = employeeRepository;
    }

    public List<Department> findAll() {
        return departmentRepository.findAll(Sort.by("name"));
    }

    public List<DepartmentSummary> findAllSummaries() {
        return findAll().stream().map(this::toSummary).toList();
    }

    public Department findById(Long id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department", id));
    }

    public DepartmentSummary findSummary(Long id) {
        return toSummary(findById(id));
    }

    public long count() {
        return departmentRepository.count();
    }

    @Transactional
    public Department create(String name) {
        String trimmed = name.trim();
        if (departmentRepository.existsByNameIgnoreCase(trimmed)) {
            throw new BusinessRuleException("A department named '" + trimmed + "' already exists.");
        }
        Department department = new Department();
        department.setName(trimmed);
        return departmentRepository.save(department);
    }

    @Transactional
    public Department update(Long id, String name) {
        Department department = findById(id);
        String trimmed = name.trim();
        if (!department.getName().equalsIgnoreCase(trimmed) && departmentRepository.existsByNameIgnoreCase(trimmed)) {
            throw new BusinessRuleException("A department named '" + trimmed + "' already exists.");
        }
        department.setName(trimmed);
        // no explicit save(): the entity is managed, so the change is flushed on commit (dirty checking)
        return department;
    }

    @Transactional
    public void delete(Long id) {
        Department department = findById(id);
        long employees = employeeRepository.countByDepartment(department);
        if (employees > 0) {
            throw new BusinessRuleException("Cannot delete department '" + department.getName()
                    + "': it still has " + employees + " employee(s). Reassign them first.");
        }
        departmentRepository.delete(department);
    }

    private DepartmentSummary toSummary(Department department) {
        return new DepartmentSummary(
                department.getId(), department.getName(), employeeRepository.countByDepartment(department));
    }
}
