package com.vistula.payroll.controller.form;

import com.vistula.payroll.model.Department;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Backing object for the department HTML form (a DTO, not the JPA entity). */
public class DepartmentForm {

    private Long id;

    @NotBlank(message = "Department name is required")
    @Size(max = 80, message = "Department name must be at most 80 characters")
    private String name;

    public static DepartmentForm from(Department department) {
        DepartmentForm form = new DepartmentForm();
        form.setId(department.getId());
        form.setName(department.getName());
        return form;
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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
