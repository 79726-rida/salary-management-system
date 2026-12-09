package com.vistula.payroll.controller;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vistula.payroll.model.Department;
import com.vistula.payroll.model.Employee;
import com.vistula.payroll.repository.DepartmentRepository;
import com.vistula.payroll.repository.EmployeeRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

/** List / detail / edit / delete through the server-rendered UI, including invalid form submissions. */
@SpringBootTest
@AutoConfigureMockMvc
class CrudPagesIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    private Department department;
    private Employee employee;

    @BeforeEach
    void setUp() {
        department = new Department();
        department.setName("Crud Dept " + System.nanoTime());
        department = departmentRepository.save(department);

        employee = new Employee();
        employee.setFullName("Crud Employee");
        employee.setEmail("crud-" + System.nanoTime() + "@example.com");
        employee.setJobTitle("Analyst");
        employee.setBaseSalary(new BigDecimal("6500.00"));
        employee.setHireDate(LocalDate.of(2025, 2, 1));
        employee.setDepartment(department);
        employee = employeeRepository.save(employee);
    }

    @Test
    void employeeDetailPageShowsEmployeeAndPayslipSection() throws Exception {
        mockMvc.perform(get("/employees/{id}", employee.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Crud Employee")))
                .andExpect(content().string(containsString(department.getName())))
                .andExpect(content().string(containsString("Payslips")));
    }

    @Test
    void departmentDetailPageListsItsEmployees() throws Exception {
        mockMvc.perform(get("/departments/{id}", department.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Crud Employee")));
    }

    @Test
    void unknownEmployeeRendersNotFoundPageWith404() throws Exception {
        mockMvc.perform(get("/employees/{id}", 999_999))
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("Employee 999999 not found")));
    }

    @Test
    void editFormIsPrefilledFromTheEntity() throws Exception {
        mockMvc.perform(get("/employees/{id}/edit", employee.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"Crud Employee\"")))
                .andExpect(content().string(containsString("value=\"2025-02-01\"")));
    }

    @Test
    void invalidEmployeeFormIsRerenderedWithFieldErrors() throws Exception {
        mockMvc.perform(post("/employees")
                        .param("fullName", "")
                        .param("email", "not-an-email")
                        .param("jobTitle", "Dev")
                        .param("baseSalary", "-5")
                        .param("contractType", "B2B")
                        .param("hireDate", "2999-01-01"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("employee", "fullName", "email", "baseSalary", "hireDate"))
                .andExpect(content().string(containsString("Hire date cannot be in the future")));
    }

    @Test
    void updatingAnEmployeeRedirectsToTheList() throws Exception {
        mockMvc.perform(post("/employees")
                        .param("id", String.valueOf(employee.getId()))
                        .param("fullName", "Crud Employee Renamed")
                        .param("email", employee.getEmail())
                        .param("jobTitle", "Senior Analyst")
                        .param("baseSalary", "7000.00")
                        .param("contractType", "B2B")
                        .param("hireDate", "2025-02-01")
                        .param("departmentId", String.valueOf(department.getId())))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/employees"));

        mockMvc.perform(get("/employees/{id}", employee.getId()))
                .andExpect(content().string(containsString("Crud Employee Renamed")));
    }

    @Test
    void deletingADepartmentWithEmployeesIsRefusedWithAFlashError() throws Exception {
        mockMvc.perform(post("/departments/{id}/delete", department.getId()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("error", containsString("still has 1 employee")));
    }
}
