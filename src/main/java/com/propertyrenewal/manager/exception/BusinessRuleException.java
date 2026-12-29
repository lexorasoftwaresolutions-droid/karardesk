package com.propertyrenewal.manager.exception;

/** A request that is well-formed but breaks a business rule (e.g. renewing an agreement twice). */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
