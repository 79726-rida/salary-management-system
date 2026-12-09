package com.vistula.payroll.controller;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vistula.payroll.model.Department;
import com.vistula.payroll.model.Employee;
import com.vistula.payroll.repository.DepartmentRepository;
import com.vistula.payroll.repository.EmployeeRepository;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

/**
 * End-to-end test of the main MVC workflow (not just unit tests of isolated
 * pieces): create a department and an employee through the real controllers
 * and a real (in-memory) database, generate a payslip for them, view it, and
 * confirm the business rule that forbids a second payslip for the same
 * employee + period.
 */
@SpringBootTest
@AutoConfigureMockMvc
class PayslipFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    private Long employeeId;

    @BeforeEach
    void setUp() {
        Department department = new Department();
        department.setName("Integration Test Dept " + System.nanoTime());
        department = departmentRepository.save(department);

        Employee employee = new Employee();
        employee.setFullName("Integration Test Employee");
        employee.setEmail("integration-" + System.nanoTime() + "@example.com");
        employee.setJobTitle("Tester");
        employee.setBaseSalary(new java.math.BigDecimal("7000.00"));
        employee.setContractType(Employee.ContractType.EMPLOYMENT_CONTRACT);
        employee.setHireDate(LocalDate.of(2025, 1, 1));
        employee.setDepartment(department);
        employee = employeeRepository.save(employee);
        employeeId = employee.getId();
    }

    @Test
    void dashboardLoads() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dashboard")));
    }

    @Test
    void generatingAndViewingAPayslipWorksEndToEnd() throws Exception {
        String result = mockMvc.perform(post("/payslips")
                        .param("employeeId", String.valueOf(employeeId))
                        .param("period", "2026-11")
                        .param("allowance", "300.00")
                        .param("bonus", "0.00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/payslips/*"))
                .andReturn()
                .getResponse()
                .getRedirectedUrl();

        mockMvc.perform(get(result))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Integration Test Employee")))
                .andExpect(content().string(containsString("Net salary")));
    }

    @Test
    void secondPayslipForSameEmployeeAndPeriodIsRejected() throws Exception {
        mockMvc.perform(post("/payslips")
                        .param("employeeId", String.valueOf(employeeId))
                        .param("period", "2026-10")
                        .param("allowance", "0")
                        .param("bonus", "0"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(post("/payslips")
                        .param("employeeId", String.valueOf(employeeId))
                        .param("period", "2026-10")
                        .param("allowance", "0")
                        .param("bonus", "0"))
                .andExpect(status().isOk()) // re-renders the form with an error, no redirect
                .andExpect(content().string(containsString("already exists")));
    }
}
