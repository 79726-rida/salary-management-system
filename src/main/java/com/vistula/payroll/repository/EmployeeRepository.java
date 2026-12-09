package com.vistula.payroll.repository;

import com.vistula.payroll.model.Department;
import com.vistula.payroll.model.Employee;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    boolean existsByEmailIgnoreCase(String email);

    long countByDepartment(Department department);
}
