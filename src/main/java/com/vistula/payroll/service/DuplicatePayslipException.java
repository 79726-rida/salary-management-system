package com.vistula.payroll.service;

/** Thrown when a payslip already exists for a given employee + period. */
public class DuplicatePayslipException extends BusinessRuleException {
    public DuplicatePayslipException(String message) {
        super(message);
    }
}
