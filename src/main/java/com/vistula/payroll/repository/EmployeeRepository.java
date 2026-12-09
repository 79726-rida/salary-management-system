package com.vistula.payroll.repository;

import com.vistula.payroll.model.Department;
import com.vistula.payroll.model.Employee;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data generates the implementation of this interface at start-up;
 * each method name is parsed into a JPQL query (e.g. {@code countByDepartment}
 * becomes {@code select count(e) from Employee e where e.department = ?1}).
 */
public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    boolean existsByEmailIgnoreCase(String email);

    long countByDepartment(Department department);

    List<Employee> findByDepartmentOrderByFullNameAsc(Department department);
}
