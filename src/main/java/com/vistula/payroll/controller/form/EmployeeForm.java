package com.vistula.payroll.controller.form;

import com.vistula.payroll.model.Employee;
import com.vistula.payroll.service.EmployeeCommand;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * Backing object for the employee HTML form — a DTO, <b>not</b> the JPA entity.
 *
 * <p>Why not bind the {@link Employee} entity directly?
 * <ul>
 *   <li>The form posts a plain {@code departmentId}; the entity holds a {@code Department} reference.</li>
 *   <li>Binding an entity lets a crafted request set any property (mass assignment), e.g. an id.</li>
 *   <li>Validation rules for user input (max lengths, hire date not in the future) belong to the
 *       input, not to the persistence model.</li>
 * </ul>
 */
public class EmployeeForm {

    private Long id;

    @NotBlank(message = "Full name is required")
    @Size(max = 120, message = "Full name must be at most 120 characters")
    private String fullName;

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be a valid address")
    @Size(max = 160, message = "Email must be at most 160 characters")
    private String email;

    @NotBlank(message = "Job title is required")
    @Size(max = 120, message = "Job title must be at most 120 characters")
    private String jobTitle;

    @NotNull(message = "Base monthly salary is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Base salary must be positive")
    private BigDecimal baseSalary;

    @NotNull(message = "Contract type is required")
    private Employee.ContractType contractType = Employee.ContractType.EMPLOYMENT_CONTRACT;

    @NotNull(message = "Hire date is required")
    @PastOrPresent(message = "Hire date cannot be in the future")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate hireDate;

    private Long departmentId;

    /** Entity -> form, used when opening the edit page. */
    public static EmployeeForm from(Employee employee) {
        EmployeeForm form = new EmployeeForm();
        form.setId(employee.getId());
        form.setFullName(employee.getFullName());
        form.setEmail(employee.getEmail());
        form.setJobTitle(employee.getJobTitle());
        form.setBaseSalary(employee.getBaseSalary());
        form.setContractType(employee.getContractType());
        form.setHireDate(employee.getHireDate());
        form.setDepartmentId(employee.getDepartment() != null ? employee.getDepartment().getId() : null);
        return form;
    }

    /** Form -> service command, used on submit. */
    public EmployeeCommand toCommand() {
        return new EmployeeCommand(fullName, email, jobTitle, baseSalary, contractType, hireDate, departmentId);
    }

    public boolean isNew() {
        return id == null;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public void setJobTitle(String jobTitle) {
        this.jobTitle = jobTitle;
    }

    public BigDecimal getBaseSalary() {
        return baseSalary;
    }

    public void setBaseSalary(BigDecimal baseSalary) {
        this.baseSalary = baseSalary;
    }

    public Employee.ContractType getContractType() {
        return contractType;
    }

    public void setContractType(Employee.ContractType contractType) {
        this.contractType = contractType;
    }

    public LocalDate getHireDate() {
        return hireDate;
    }

    public void setHireDate(LocalDate hireDate) {
        this.hireDate = hireDate;
    }

    public Long getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(Long departmentId) {
        this.departmentId = departmentId;
    }
}
