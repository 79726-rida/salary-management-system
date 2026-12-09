package com.vistula.payroll.restapi;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class RestApiFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void listDepartmentsReturnsSeededData() throws Exception {
        mockMvc.perform(get("/api/departments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(greaterThanOrEqualTo(2)));
    }

    @Test
    void createDepartmentThenEmployeeThenPayslipViaRestApi() throws Exception {
        String deptJson = """
                {"name": "REST API Test Dept %s"}
                """.formatted(System.nanoTime());
        String deptResponse = mockMvc.perform(post("/api/departments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(deptJson))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long departmentId = objectMapper.readTree(deptResponse).get("id").asLong();

        String empJson = """
                {
                  "fullName": "REST Employee",
                  "email": "rest-%s@example.com",
                  "jobTitle": "Tester",
                  "baseSalary": 6000.00,
                  "contractType": "EMPLOYMENT_CONTRACT",
                  "hireDate": "2025-05-01",
                  "departmentId": %d
                }
                """.formatted(System.nanoTime(), departmentId);
        String empResponse = mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(empJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.departmentName").value(containsString("REST API Test Dept")))
                .andReturn().getResponse().getContentAsString();
        long employeeId = objectMapper.readTree(empResponse).get("id").asLong();

        String payslipJson = """
                {"employeeId": %d, "period": "2026-09", "allowance": 100.00, "bonus": 0}
                """.formatted(employeeId);
        mockMvc.perform(post("/api/payslips")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payslipJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.netSalary").exists())
                .andExpect(jsonPath("$.grossSalary").value(6100.0));

        // duplicate for the same employee+period must be rejected with 409
        mockMvc.perform(post("/api/payslips")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payslipJson))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(containsString("already exists")));
    }
}
