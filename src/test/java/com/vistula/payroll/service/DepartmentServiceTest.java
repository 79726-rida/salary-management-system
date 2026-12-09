package com.vistula.payroll.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.vistula.payroll.model.Department;
import com.vistula.payroll.repository.DepartmentRepository;
import com.vistula.payroll.repository.EmployeeRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DepartmentServiceTest {

    private DepartmentRepository departmentRepository;
    private EmployeeRepository employeeRepository;
    private DepartmentService service;

    @BeforeEach
    void setUp() {
        departmentRepository = mock(DepartmentRepository.class);
        employeeRepository = mock(EmployeeRepository.class);
        service = new DepartmentService(departmentRepository, employeeRepository);
    }

    @Test
    void createTrimsNameAndSaves() {
        when(departmentRepository.save(any(Department.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThat(service.create("  Legal ").getName()).isEqualTo("Legal");
    }

    @Test
    void createRejectsDuplicateNameIgnoringCase() {
        when(departmentRepository.existsByNameIgnoreCase("legal")).thenReturn(true);

        assertThatThrownBy(() -> service.create("legal")).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void deleteIsRefusedWhileEmployeesRemain() {
        Department dept = new Department();
        dept.setName("Sales");
        when(departmentRepository.findById(2L)).thenReturn(Optional.of(dept));
        when(employeeRepository.countByDepartment(dept)).thenReturn(2L);

        assertThatThrownBy(() -> service.delete(2L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("2 employee(s)");
        verify(departmentRepository, never()).delete(any());
    }

    @Test
    void deleteRemovesAnEmptyDepartment() {
        Department dept = new Department();
        dept.setName("Empty");
        when(departmentRepository.findById(3L)).thenReturn(Optional.of(dept));
        when(employeeRepository.countByDepartment(dept)).thenReturn(0L);

        service.delete(3L);

        verify(departmentRepository).delete(dept);
    }
}
