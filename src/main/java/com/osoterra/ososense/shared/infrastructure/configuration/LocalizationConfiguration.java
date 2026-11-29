package com.osoterra.ososense.shared.infrastructure.configuration;

import java.util.List;
import java.util.Locale;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

/**
 * Picks the language of the API's messages from the {@code Accept-Language} header. English
 * and Spanish are supported; a regional variant such as {@code es-419} or {@code es-PE} gets
 * Spanish, and any other language, or no header, gets English.
 */
@Configuration
class LocalizationConfiguration {

    static final Locale SPANISH = Locale.forLanguageTag("es");

    @Bean
    LocaleResolver localeResolver() {
        AcceptHeaderLocaleResolver resolver = new AcceptHeaderLocaleResolver();
        resolver.setSupportedLocales(List.of(Locale.ENGLISH, SPANISH));
        resolver.setDefaultLocale(Locale.ENGLISH);
        return resolver;
    }
}
