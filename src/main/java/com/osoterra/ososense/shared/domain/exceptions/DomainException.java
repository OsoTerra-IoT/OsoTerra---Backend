package com.osoterra.ososense.shared.domain.exceptions;

/**
 * Base type for exceptions raised by the domain model. Application and interface layers
 * translate these into command results or HTTP responses instead of exposing them as-is.
 *
 * <p>The message is usually a message key, such as {@code error.plot.not-found}, that the
 * interface layer resolves in the language of the request, filling it with the message
 * arguments. A message that is not a known key is shown unchanged.
 */
public class DomainException extends RuntimeException {

    private static final Object[] NO_ARGUMENTS = new Object[0];

    private final transient Object[] messageArguments;

    public DomainException(String message) {
        super(message);
        this.messageArguments = NO_ARGUMENTS;
    }

    public DomainException(String message, Throwable cause) {
        super(message, cause);
        this.messageArguments = NO_ARGUMENTS;
    }

    protected DomainException(String messageKey, Object[] messageArguments) {
        super(messageKey);
        this.messageArguments = messageArguments == null ? NO_ARGUMENTS : messageArguments.clone();
    }

    /** Values that fill the placeholders of the message key, in order. */
    public Object[] getMessageArguments() {
        return messageArguments.clone();
    }
}
