package com.vistula.payroll.config;

import com.vistula.payroll.model.Department;
import com.vistula.payroll.model.Employee;
import com.vistula.payroll.repository.DepartmentRepository;
import com.vistula.payroll.repository.EmployeeRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/** Seeds a couple of departments and employees on first run, so the app is demo-able immediately. */
@Component
public class DemoDataSeeder implements CommandLineRunner {

    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;

    public DemoDataSeeder(DepartmentRepository departmentRepository, EmployeeRepository employeeRepository) {
        this.departmentRepository = departmentRepository;
        this.employeeRepository = employeeRepository;
    }

    @Override
    public void run(String... args) {
        if (departmentRepository.count() > 0) {
            return;
        }

        Department engineering = new Department();
        engineering.setName("Engineering");
        Department sales = new Department();
        sales.setName("Sales");
        departmentRepository.save(engineering);
        departmentRepository.save(sales);

        employeeRepository.save(employee(
                "Anna Kowalska", "anna.kowalska@example.com", "Backend Developer",
                new BigDecimal("9500.00"), Employee.ContractType.EMPLOYMENT_CONTRACT,
                LocalDate.of(2024, 3, 1), engineering));

        employeeRepository.save(employee(
                "Piotr Nowak", "piotr.nowak@example.com", "Frontend Developer",
                new BigDecimal("8200.00"), Employee.ContractType.EMPLOYMENT_CONTRACT,
                LocalDate.of(2024, 6, 15), engineering));

        employeeRepository.save(employee(
                "Maria Wiśniewska", "maria.wisniewska@example.com", "Sales Representative",
                new BigDecimal("6000.00"), Employee.ContractType.CONTRACT_OF_MANDATE,
                LocalDate.of(2025, 1, 10), sales));
    }

    private Employee employee(
            String fullName,
            String email,
            String jobTitle,
            BigDecimal baseSalary,
            Employee.ContractType contractType,
            LocalDate hireDate,
            Department department) {
        Employee employee = new Employee();
        employee.setFullName(fullName);
        employee.setEmail(email);
        employee.setJobTitle(jobTitle);
        employee.setBaseSalary(baseSalary);
        employee.setContractType(contractType);
        employee.setHireDate(hireDate);
        employee.setDepartment(department);
        return employee;
    }
}
