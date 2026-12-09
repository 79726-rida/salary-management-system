package com.vistula.payroll.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.vistula.payroll.model.Department;
import com.vistula.payroll.model.Employee;
import com.vistula.payroll.repository.EmployeeRepository;
import com.vistula.payroll.repository.PayslipRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Pure unit test: dependencies are mocks passed through the constructor, no Spring context. */
class EmployeeServiceTest {

    private EmployeeRepository employeeRepository;
    private PayslipRepository payslipRepository;
    private DepartmentService departmentService;
    private EmployeeService service;

    @BeforeEach
    void setUp() {
        employeeRepository = mock(EmployeeRepository.class);
        payslipRepository = mock(PayslipRepository.class);
        departmentService = mock(DepartmentService.class);
        service = new EmployeeService(employeeRepository, payslipRepository, departmentService);
    }

    private EmployeeCommand command(String email, Long departmentId) {
        return new EmployeeCommand("  Jan Kowalski ", email, "Dev", new BigDecimal("5000"), null,
                LocalDate.of(2025, 1, 1), departmentId);
    }

    @Test
    void createResolvesDepartmentTrimsInputAndDefaultsContractType() {
        Department dept = new Department();
        dept.setId(7L);
        when(departmentService.findById(7L)).thenReturn(dept);
        when(employeeRepository.save(any(Employee.class))).thenAnswer(inv -> inv.getArgument(0));

        Employee saved = service.create(command("jan@example.com", 7L));

        assertThat(saved.getFullName()).isEqualTo("Jan Kowalski");
        assertThat(saved.getDepartment()).isSameAs(dept);
        assertThat(saved.getContractType()).isEqualTo(Employee.ContractType.EMPLOYMENT_CONTRACT);
    }

    @Test
    void createRejectsDuplicateEmail() {
        when(employeeRepository.existsByEmailIgnoreCase("jan@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.create(command("jan@example.com", null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already exists");
        verify(employeeRepository, never()).save(any());
    }

    @Test
    void updateAllowsKeepingTheSameEmail() {
        Employee existing = new Employee();
        existing.setEmail("jan@example.com");
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(employeeRepository.existsByEmailIgnoreCase("jan@example.com")).thenReturn(true);

        Employee updated = service.update(1L, command("JAN@example.com", null));

        assertThat(updated.getEmail()).isEqualTo("JAN@example.com");
    }

    @Test
    void findByIdThrowsNotFoundForUnknownId() {
        when(employeeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Employee 99 not found");
    }

    @Test
    void deleteIsRefusedWhenPayslipsExist() {
        Employee existing = new Employee();
        existing.setFullName("Jan");
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(payslipRepository.countByEmployee(existing)).thenReturn(3L);

        assertThatThrownBy(() -> service.delete(1L)).isInstanceOf(BusinessRuleException.class);
        verify(employeeRepository, never()).delete(any());
    }
}
