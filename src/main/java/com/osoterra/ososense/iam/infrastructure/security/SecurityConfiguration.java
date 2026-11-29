package com.osoterra.ososense.iam.infrastructure.security;

import com.osoterra.ososense.shared.interfaces.rest.ApiMessages;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.servlet.LocaleResolver;

@Configuration
@EnableMethodSecurity
class SecurityConfiguration {

    @Bean
    SecurityFilterChain filterChain(
            HttpSecurity http, JwtTokenService jwtTokenService, ApiMessages messages, LocaleResolver localeResolver)
            throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/api/v1/auth/**").permitAll()
                        .requestMatchers("/api/v1/payments/webhook").permitAll()
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/crops/**", "/api/v1/subscription-plans/**").permitAll()
                        // The Edge Service authenticates with its own API key, checked by the ingestion controller.
                        .requestMatchers(HttpMethod.POST, "/api/v1/soil-readings/batches").permitAll()
                        .requestMatchers("/error").permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, ex) -> writeError(
                                request, response, HttpStatus.UNAUTHORIZED, "error.auth.required",
                                messages, localeResolver))
                        .accessDeniedHandler((request, response, ex) -> writeError(
                                request, response, HttpStatus.FORBIDDEN, "error.auth.access-denied",
                                messages, localeResolver)))
                .addFilterBefore(new JwtAuthenticationFilter(jwtTokenService), UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    /**
     * Writes the shared error body from the security filters, which run before Spring MVC and
     * therefore resolve the request's language themselves.
     */
    private static void writeError(
            HttpServletRequest request, HttpServletResponse response, HttpStatus status, String messageKey,
            ApiMessages messages, LocaleResolver localeResolver) throws IOException {
        String message = messages.get(localeResolver.resolveLocale(request), messageKey);
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("{\"message\":\"" + message.replace("\"", "\\\"") + "\",\"fieldErrors\":{}}");
    }
}
