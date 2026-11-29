package com.osoterra.ososense.shared.interfaces.rest;

import com.osoterra.ososense.shared.domain.model.Identifier;
import java.util.Arrays;
import java.util.Locale;
import org.springframework.context.MessageSource;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

/**
 * Resolves the user-facing messages of the API in the language of the request, from
 * {@code messages.properties} (English, the default) and {@code messages_es.properties}.
 * A message that is not a known key is returned unchanged, so free text still reaches the user.
 */
@Component
public class ApiMessages {

    private final MessageSource messageSource;

    ApiMessages(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    /** Resolves a key, or returns the text itself, in the locale of the current request. */
    public String get(String keyOrText, Object... arguments) {
        return get(LocaleContextHolder.getLocale(), keyOrText, arguments);
    }

    /** Resolves a key, or returns the text itself, in the given locale. */
    public String get(Locale locale, String keyOrText, Object... arguments) {
        if (keyOrText == null) {
            return null;
        }
        return messageSource.getMessage(keyOrText, displayable(arguments), keyOrText, locale);
    }

    /** Resolves a validation error, falling back to its default message. */
    public String get(MessageSourceResolvable resolvable) {
        return messageSource.getMessage(resolvable, LocaleContextHolder.getLocale());
    }

    // Ids are shown as plain numbers: no thousands separator and no wrapper type name.
    private static Object[] displayable(Object[] arguments) {
        if (arguments == null) {
            return new Object[0];
        }
        return Arrays.stream(arguments).map(ApiMessages::displayable).toArray();
    }

    private static Object displayable(Object argument) {
        if (argument instanceof Identifier identifier) {
            return String.valueOf(identifier.value());
        }
        if (argument instanceof Number || argument == null) {
            return String.valueOf(argument);
        }
        return argument;
    }
}
