package com.vistula.payroll.restapi;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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
                .andExpect(jsonPath("$.detail").value(containsString("already exists")));
    }

    @Test
    void employeesAreReturnedAsAPage() throws Exception {
        mockMvc.perform(get("/api/employees").param("page", "0").param("size", "2").param("sort", "fullName"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(greaterThanOrEqualTo(3)));
    }

    @Test
    void departmentCanBeCreatedUpdatedAndDeleted() throws Exception {
        String name = "CRUD Dept " + System.nanoTime();
        String response = mockMvc.perform(post("/api/departments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"%s\"}".formatted(name)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/departments/")))
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(response).get("id").asLong();

        mockMvc.perform(put("/api/departments/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"%s renamed\"}".formatted(name)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(name + " renamed"));

        mockMvc.perform(delete("/api/departments/{id}", id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/departments/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void employeeCanBeReplacedWithPut() throws Exception {
        String email = "put-" + System.nanoTime() + "@example.com";
        String body = """
                {"fullName": "Put Employee", "email": "%s", "jobTitle": "Dev",
                 "baseSalary": 5000, "contractType": "B2B", "hireDate": "2025-01-01"}
                """.formatted(email);
        String response = mockMvc.perform(post("/api/employees").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(response).get("id").asLong();

        mockMvc.perform(put("/api/employees/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body.replace("5000", "5500").replace("\"Dev\"", "\"Senior Dev\"")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobTitle").value("Senior Dev"))
                .andExpect(jsonPath("$.baseSalary").value(5500));
    }

    @Test
    void responsesCarryARequestIdHeader() throws Exception {
        mockMvc.perform(get("/api/departments").header("X-Request-Id", "demo-123"))
                .andExpect(header().string("X-Request-Id", "demo-123"));
    }
}
