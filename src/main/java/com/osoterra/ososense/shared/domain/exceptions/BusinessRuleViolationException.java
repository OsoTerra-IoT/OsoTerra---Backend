package com.osoterra.ososense.shared.domain.exceptions;

/**
 * Raised when an operation would violate an invariant or policy of the domain.
 */
public class BusinessRuleViolationException extends DomainException {

    public BusinessRuleViolationException(String message) {
        super(message);
    }

    /** Builds the exception from a message key and the values of its placeholders. */
    public BusinessRuleViolationException(String messageKey, Object... messageArguments) {
        super(messageKey, messageArguments);
    }
}
