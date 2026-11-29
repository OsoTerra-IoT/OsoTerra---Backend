package com.osoterra.ososense.iam.interfaces.rest.controllers;

import com.osoterra.ososense.iam.domain.exceptions.FamilyInvitationExpiredException;
import com.osoterra.ososense.iam.domain.exceptions.InvalidCredentialsException;
import com.osoterra.ososense.shared.interfaces.rest.ApiErrorResource;
import com.osoterra.ososense.shared.interfaces.rest.ApiMessages;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Translates this context's own domain errors; everything else falls through to the
 * shared global handler.
 */
@RestControllerAdvice(basePackages = "com.osoterra.ososense.iam.interfaces")
@Order(Ordered.HIGHEST_PRECEDENCE)
class DomainExceptionHandler {

    private final ApiMessages messages;

    DomainExceptionHandler(ApiMessages messages) {
        this.messages = messages;
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    ResponseEntity<ApiErrorResource> handleInvalidCredentials(InvalidCredentialsException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ApiErrorResource.of(messages.get(ex.getMessage(), ex.getMessageArguments())));
    }

    /** An expired family invitation is gone for good: the farmer has to send a new one. */
    @ExceptionHandler(FamilyInvitationExpiredException.class)
    ResponseEntity<ApiErrorResource> handleExpiredInvitation(FamilyInvitationExpiredException ex) {
        return ResponseEntity.status(HttpStatus.GONE)
                .body(ApiErrorResource.of(messages.get(ex.getMessage(), ex.getMessageArguments())));
    }
}
