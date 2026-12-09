package com.vistula.payroll.service;

/**
 * Thrown when a request is well-formed but violates a business rule
 * (duplicate name, deleting a department that still has employees, ...).
 * Mapped to HTTP 409 Conflict on the REST API and to a flash/form error on the web UI.
 */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
