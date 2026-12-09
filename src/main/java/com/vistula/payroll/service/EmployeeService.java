package com.vistula.payroll.service;

import com.vistula.payroll.model.Department;
import com.vistula.payroll.model.Employee;
import com.vistula.payroll.repository.EmployeeRepository;
import com.vistula.payroll.repository.PayslipRepository;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Business logic for employees: uniqueness of e-mail, department resolution, safe deletion. */
@Service
@Transactional(readOnly = true)
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final PayslipRepository payslipRepository;
    private final DepartmentService departmentService;

    public EmployeeService(
            EmployeeRepository employeeRepository,
            PayslipRepository payslipRepository,
            DepartmentService departmentService) {
        this.employeeRepository = employeeRepository;
        this.payslipRepository = payslipRepository;
        this.departmentService = departmentService;
    }

    public List<Employee> findAll() {
        return employeeRepository.findAll(Sort.by("fullName"));
    }

    public Page<Employee> findAll(Pageable pageable) {
        return employeeRepository.findAll(pageable);
    }

    public List<Employee> findByDepartment(Long departmentId) {
        return employeeRepository.findByDepartmentOrderByFullNameAsc(departmentService.findById(departmentId));
    }

    public Employee findById(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", id));
    }

    public long count() {
        return employeeRepository.count();
    }

    @Transactional
    public Employee create(EmployeeCommand command) {
        if (employeeRepository.existsByEmailIgnoreCase(command.email())) {
            throw new BusinessRuleException("An employee with e-mail " + command.email() + " already exists.");
        }
        Employee employee = new Employee();
        apply(command, employee);
        return employeeRepository.save(employee);
    }

    @Transactional
    public Employee update(Long id, EmployeeCommand command) {
        Employee employee = findById(id);
        if (!employee.getEmail().equalsIgnoreCase(command.email())
                && employeeRepository.existsByEmailIgnoreCase(command.email())) {
            throw new BusinessRuleException("An employee with e-mail " + command.email() + " already exists.");
        }
        apply(command, employee);
        return employee;
    }

    @Transactional
    public void delete(Long id) {
        Employee employee = findById(id);
        long payslips = payslipRepository.countByEmployee(employee);
        if (payslips > 0) {
            throw new BusinessRuleException("Cannot delete " + employee.getFullName() + ": " + payslips
                    + " payslip(s) reference this employee and payroll records must be kept.");
        }
        employeeRepository.delete(employee);
    }

    private void apply(EmployeeCommand command, Employee employee) {
        employee.setFullName(command.fullName().trim());
        employee.setEmail(command.email().trim());
        employee.setJobTitle(command.jobTitle().trim());
        employee.setBaseSalary(command.baseSalary());
        employee.setContractType(command.contractType() != null
                ? command.contractType()
                : Employee.ContractType.EMPLOYMENT_CONTRACT);
        employee.setHireDate(command.hireDate());
        Department department = command.departmentId() == null ? null : departmentService.findById(command.departmentId());
        employee.setDepartment(department);
    }
}
