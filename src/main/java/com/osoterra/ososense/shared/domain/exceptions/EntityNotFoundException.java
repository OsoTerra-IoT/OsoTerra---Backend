package com.osoterra.ososense.shared.domain.exceptions;

/**
 * Raised when an aggregate or entity is looked up by identity and does not exist.
 */
public class EntityNotFoundException extends DomainException {

    public EntityNotFoundException(String message) {
        super(message);
    }

    /** Builds the exception from a message key and the values of its placeholders. */
    public EntityNotFoundException(String messageKey, Object... messageArguments) {
        super(messageKey, messageArguments);
    }
}
