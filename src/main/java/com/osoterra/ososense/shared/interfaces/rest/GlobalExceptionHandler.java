package com.osoterra.ososense.shared.interfaces.rest;

import com.osoterra.ososense.shared.domain.exceptions.BusinessRuleViolationException;
import com.osoterra.ososense.shared.domain.exceptions.DomainException;
import com.osoterra.ososense.shared.domain.exceptions.EntityNotFoundException;
import com.osoterra.ososense.shared.domain.exceptions.ForbiddenOperationException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Translates domain and request errors of every bounded context into consistent HTTP
 * responses, with the message in the language of the request's {@code Accept-Language}
 * header. Context-specific advices take precedence over this one.
 */
@RestControllerAdvice
@Order(Ordered.LOWEST_PRECEDENCE)
class GlobalExceptionHandler {

    private final ApiMessages messages;

    GlobalExceptionHandler(ApiMessages messages) {
        this.messages = messages;
    }

    @ExceptionHandler(EntityNotFoundException.class)
    ResponseEntity<ApiErrorResource> handleNotFound(EntityNotFoundException ex) {
        return error(HttpStatus.NOT_FOUND, ex);
    }

    @ExceptionHandler(BusinessRuleViolationException.class)
    ResponseEntity<ApiErrorResource> handleBusinessRule(BusinessRuleViolationException ex) {
        return error(HttpStatus.CONFLICT, ex);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<ApiErrorResource> handleBadRequest(IllegalArgumentException ex) {
        return error(HttpStatus.BAD_REQUEST, messages.get(ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<ApiErrorResource> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return error(HttpStatus.BAD_REQUEST, messages.get("error.request.invalid-parameter", ex.getName()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ApiErrorResource> handleUnreadableBody(HttpMessageNotReadableException ex) {
        return error(HttpStatus.BAD_REQUEST, messages.get("error.request.unreadable"));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiErrorResource> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> fields = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(error -> fields.putIfAbsent(error.getField(), messages.get(error)));
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ApiErrorResource(messages.get("error.request.invalid-fields"), fields));
    }

    @ExceptionHandler(ForbiddenOperationException.class)
    ResponseEntity<ApiErrorResource> handleForbidden(ForbiddenOperationException ex) {
        return error(HttpStatus.FORBIDDEN, ex);
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ApiErrorResource> handleAccessDenied(AccessDeniedException ex) {
        return error(HttpStatus.FORBIDDEN, messages.get("error.auth.access-denied"));
    }

    @ExceptionHandler(AuthenticationException.class)
    ResponseEntity<ApiErrorResource> handleUnauthenticated(AuthenticationException ex) {
        return error(HttpStatus.UNAUTHORIZED, messages.get(ex.getMessage()));
    }

    private ResponseEntity<ApiErrorResource> error(HttpStatus status, DomainException ex) {
        return error(status, messages.get(ex.getMessage(), ex.getMessageArguments()));
    }

    private static ResponseEntity<ApiErrorResource> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(ApiErrorResource.of(message));
    }
}
