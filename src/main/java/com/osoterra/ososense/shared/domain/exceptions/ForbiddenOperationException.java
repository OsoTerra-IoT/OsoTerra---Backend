package com.osoterra.ososense.shared.domain.exceptions;

/**
 * Raised when the requesting user is authenticated but not allowed to act on the target
 * aggregate, for example when changing a farm they do not own.
 */
public class ForbiddenOperationException extends DomainException {

    public ForbiddenOperationException(String message) {
        super(message);
    }

    /** Builds the exception from a message key and the values of its placeholders. */
    public ForbiddenOperationException(String messageKey, Object... messageArguments) {
        super(messageKey, messageArguments);
    }
}
