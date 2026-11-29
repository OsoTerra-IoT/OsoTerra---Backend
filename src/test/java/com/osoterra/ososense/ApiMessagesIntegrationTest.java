package com.osoterra.ososense;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.osoterra.ososense.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * TS05: the API answers its error messages in Spanish when the request asks for Spanish in
 * {@code Accept-Language}, and in English, the default, for any other language.
 */
@AutoConfigureMockMvc
class ApiMessagesIntegrationTest extends IntegrationTest {

    private static final String EMAIL = "i18n.farmer@example.com";

    @Autowired
    private MockMvc mvc;

    private String token;

    @BeforeEach
    void signIn() throws Exception {
        // The account may already exist from an earlier test of the same run.
        mvc.perform(json(post("/api/v1/auth/signup"), """
                {"email":"%s","password":"Secreto123","firstName":"Lucia","lastName":"Paz","role":"FARMER"}"""
                .formatted(EMAIL)));
        token = JsonPath.read(mvc.perform(json(post("/api/v1/auth/signin"), """
                {"email":"%s","password":"Secreto123"}""".formatted(EMAIL)))
                .andReturn().getResponse().getContentAsString(), "$.token");
    }

    @Test
    void latinAmericanSpanishGetsDomainErrorsInSpanish() throws Exception {
        mvc.perform(auth(get("/api/v1/plots/987654")).header(HttpHeaders.ACCEPT_LANGUAGE, "es-419"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No se encontró la parcela con id 987654"));
    }

    @Test
    void plainSpanishGetsDomainErrorsInSpanish() throws Exception {
        mvc.perform(json(post("/api/v1/auth/signin"), """
                {"email":"%s","password":"Equivocada999"}""".formatted(EMAIL))
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "es"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Correo o contraseña incorrectos"));
    }

    @Test
    void spanishGetsValidationErrorsInSpanish() throws Exception {
        mvc.perform(json(post("/api/v1/auth/signup"), """
                {"email":"no-es-correo","password":"corta","firstName":"","lastName":"Paz","role":"FARMER"}""")
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "es-419,es;q=0.9"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("La solicitud tiene campos no válidos"))
                .andExpect(jsonPath("$.fieldErrors.email").value("debe ser un correo electrónico válido"))
                .andExpect(jsonPath("$.fieldErrors.password").value("debe tener al menos 8 caracteres"))
                .andExpect(jsonPath("$.fieldErrors.firstName").value("no debe estar vacío"));
    }

    @Test
    void spanishGetsTheAuthenticationErrorOfTheSecurityFilterInSpanish() throws Exception {
        mvc.perform(get("/api/v1/farms/mine").header(HttpHeaders.ACCEPT_LANGUAGE, "es-PE"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Se requiere iniciar sesión"));
    }

    @Test
    void anUnsupportedLanguageGetsEnglish() throws Exception {
        mvc.perform(auth(get("/api/v1/plots/987654")).header(HttpHeaders.ACCEPT_LANGUAGE, "fr"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Plot not found for id 987654"));
        mvc.perform(json(post("/api/v1/auth/signup"), """
                {"email":"no-es-correo","password":"corta","firstName":"Lucia","lastName":"Paz","role":"FARMER"}""")
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "fr-FR"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The request has invalid fields"))
                .andExpect(jsonPath("$.fieldErrors.password").value("must have at least 8 characters"));
        mvc.perform(get("/api/v1/farms/mine").header(HttpHeaders.ACCEPT_LANGUAGE, "de"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Authentication is required"));
    }

    @Test
    void noLanguageHeaderGetsEnglish() throws Exception {
        mvc.perform(auth(get("/api/v1/plots/987654")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Plot not found for id 987654"));
    }

    private MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request) {
        return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String content) {
        return request.contentType(MediaType.APPLICATION_JSON).content(content);
    }
}
