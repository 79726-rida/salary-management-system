package com.vistula.payroll.service;

/**
 * Thrown by the service layer when a requested entity does not exist.
 * Mapped to HTTP 404 by both the MVC and the REST exception handlers,
 * so controllers never have to deal with {@code Optional.empty()} themselves.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String resource, Object id) {
        super(resource + " " + id + " not found");
    }
}
