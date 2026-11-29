package com.osoterra.ososense;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.osoterra.ososense.support.IntegrationTest;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * US14: a farmer invites a relative by email; once the relative accepts with the account
 * registered under that email, they read every plot of the farmer, its readings and alerts,
 * but cannot change anything. An invitation older than 7 days can no longer be accepted.
 */
@AutoConfigureMockMvc
class FamilyAccessIntegrationTest extends IntegrationTest {

    private static final String EDGE_KEY = "local-edge-key";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void anAcceptedRelativeReadsAllTheFarmerPlotsAndAlertsButCannotChangeThem() throws Exception {
        String farmer = signUpAndSignIn("julia.farmer@example.com", "Julia", "Huaman");
        String relative = signUpAndSignIn("tomas.son@example.com", "Tomas", "Huaman");
        Integer deviceId = setUpPlotWithDevice(farmer, "Lote Familia", "OSO-FAM-0001");
        Integer plotId = plotOf(farmer, deviceId);
        Integer secondPlotId = createPlot(farmer, "Lote Familia Dos");
        sendReading(deviceId, "5.0");
        Integer alertId = JsonPath.read(body(mvc.perform(
                auth(get("/api/v1/salinity-alerts").param("plotId", plotId.toString()), farmer))), "$[0].id");

        mvc.perform(auth(get("/api/v1/plots/" + plotId), relative)).andExpect(status().isForbidden());

        String invitation = body(mvc.perform(auth(json(post("/api/v1/family-invitations"), """
                {"inviteeEmail":"Tomas.Son@Example.com"}"""), farmer))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.inviteeEmail").value("tomas.son@example.com"))
                .andExpect(jsonPath("$.farmerName").value("Julia Huaman"))
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.expiresAt").exists()));
        Integer invitationId = JsonPath.read(invitation, "$.id");
        mvc.perform(auth(json(post("/api/v1/family-invitations"), """
                {"inviteeEmail":"tomas.son@example.com"}"""), farmer))
                .andExpect(status().isConflict());

        mvc.perform(auth(get("/api/v1/family-invitations"), relative))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(invitationId))
                .andExpect(jsonPath("$[0].status").value("PENDING"));
        mvc.perform(auth(post("/api/v1/family-invitations/" + invitationId + "/acceptance"), farmer))
                .andExpect(status().isForbidden());
        mvc.perform(auth(post("/api/v1/family-invitations/" + invitationId + "/acceptance"), relative))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));
        mvc.perform(auth(post("/api/v1/family-invitations/" + invitationId + "/acceptance"), relative))
                .andExpect(status().isConflict());

        // Read access to every plot of the farmer: detail, readings, alerts and dashboard.
        String shared = body(mvc.perform(auth(get("/api/v1/shared-plots"), relative))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2)));
        List<Integer> sharedIds = JsonPath.read(shared, "$[*].id");
        org.assertj.core.api.Assertions.assertThat(sharedIds).containsExactlyInAnyOrder(plotId, secondPlotId);
        mvc.perform(auth(get("/api/v1/plots/" + plotId), relative)).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Lote Familia"));
        mvc.perform(auth(get("/api/v1/plots/" + secondPlotId), relative)).andExpect(status().isOk());
        mvc.perform(auth(get("/api/v1/soil-readings").param("plotId", plotId.toString()), relative))
                .andExpect(status().isOk());
        mvc.perform(auth(get("/api/v1/salinity-alerts").param("plotId", plotId.toString()), relative))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(alertId));
        mvc.perform(auth(get("/api/v1/salinity-alerts/" + alertId), relative)).andExpect(status().isOk());
        mvc.perform(auth(get("/api/v1/dashboard/plots/" + plotId), relative)).andExpect(status().isOk());

        // No write access and no actions on the data.
        mvc.perform(auth(post("/api/v1/salinity-alerts/" + alertId + "/acknowledgement"), relative)
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "es-419"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Tu acceso a la parcela " + plotId + " es de solo lectura"));
        mvc.perform(auth(json(post("/api/v1/salinity-alerts/" + alertId + "/corrective-actions"), """
                {"actionType":"LEACHING","executedAt":"2026-09-30","notes":"Riego"}"""), relative))
                .andExpect(status().isForbidden());
        mvc.perform(auth(json(put("/api/v1/plots/" + plotId), """
                {"name":"Cambiada","areaHectares":3.0,"latitude":-5.19,"longitude":-80.63}"""), relative))
                .andExpect(status().isForbidden());
        mvc.perform(auth(post("/api/v1/plots/" + plotId + "/deactivation"), relative))
                .andExpect(status().isForbidden());
        mvc.perform(auth(json(post("/api/v1/calibration-records"), """
                {"deviceId":%d,"labConductivityDsM":2.0,"samplingDate":"2026-09-30","laboratoryName":"Lab",
                 "deviceReadingAtSampling":2.1}""".formatted(deviceId)), relative))
                .andExpect(status().isForbidden());
        mvc.perform(auth(json(post("/api/v1/plot-reports"), """
                {"plotId":%d,"periodStart":"2026-09-01","periodEnd":"2026-09-30"}""".formatted(plotId)), relative))
                .andExpect(status().isForbidden());
        mvc.perform(auth(delete("/api/v1/family-invitations/" + invitationId), relative))
                .andExpect(status().isForbidden());
        mvc.perform(auth(post("/api/v1/salinity-alerts/" + alertId + "/acknowledgement"), farmer))
                .andExpect(status().isOk());

        // Revoking an accepted invitation removes the access.
        mvc.perform(auth(delete("/api/v1/family-invitations/" + invitationId), farmer))
                .andExpect(status().isNoContent());
        mvc.perform(auth(get("/api/v1/plots/" + plotId), relative)).andExpect(status().isForbidden());
        mvc.perform(auth(get("/api/v1/shared-plots"), relative))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        mvc.perform(auth(get("/api/v1/family-invitations"), farmer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("REVOKED"));
        mvc.perform(auth(delete("/api/v1/family-invitations/" + invitationId), farmer))
                .andExpect(status().isConflict());
    }

    @Test
    void anInvitationOlderThanSevenDaysCannotBeAccepted() throws Exception {
        String farmer = signUpAndSignIn("hugo.farmer@example.com", "Hugo", "Vargas");
        String relative = signUpAndSignIn("elena.niece@example.com", "Elena", "Vargas");
        Integer plotId = createPlot(farmer, "Lote Antiguo");
        Integer invitationId = JsonPath.read(body(mvc.perform(auth(json(post("/api/v1/family-invitations"), """
                {"inviteeEmail":"elena.niece@example.com"}"""), farmer)).andExpect(status().isCreated())), "$.id");
        ageInvitation(invitationId, 8);

        mvc.perform(auth(get("/api/v1/family-invitations"), relative))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("EXPIRED"));
        mvc.perform(auth(post("/api/v1/family-invitations/" + invitationId + "/acceptance"), relative))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.message").value(
                        "This invitation expired because it was sent more than 7 days ago. "
                                + "Ask the farmer to send you a new one."));
        mvc.perform(auth(post("/api/v1/family-invitations/" + invitationId + "/acceptance"), relative)
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "es-419"))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.message").value(
                        "Esta invitación venció porque se envió hace más de 7 días. "
                                + "Pide al agricultor que te envíe una nueva."));
        mvc.perform(auth(get("/api/v1/plots/" + plotId), relative)).andExpect(status().isForbidden());

        // The farmer can send a new one, which works as usual.
        Integer newInvitationId = JsonPath.read(body(mvc.perform(auth(json(post("/api/v1/family-invitations"), """
                {"inviteeEmail":"elena.niece@example.com"}"""), farmer)).andExpect(status().isCreated())), "$.id");
        mvc.perform(auth(post("/api/v1/family-invitations/" + newInvitationId + "/acceptance"), relative))
                .andExpect(status().isOk());
        mvc.perform(auth(get("/api/v1/plots/" + plotId), relative)).andExpect(status().isOk());
    }

    @Test
    void onlyAFarmerInvitesAndOnlyTheInvitedEmailAccepts() throws Exception {
        String farmer = signUpAndSignIn("rita.farmer@example.com", "Rita", "Lopez");
        String intruder = signUpAndSignIn("intruso.family@example.com", "Ivan", "Rojas");
        String advisor = signUpAndSignInAdvisor("mario.advisor.family@example.com");

        mvc.perform(auth(json(post("/api/v1/family-invitations"), """
                {"inviteeEmail":"alguien@example.com"}"""), advisor))
                .andExpect(status().isForbidden());
        mvc.perform(auth(json(post("/api/v1/family-invitations"), """
                {"inviteeEmail":"rita.farmer@example.com"}"""), farmer))
                .andExpect(status().isConflict());
        mvc.perform(auth(json(post("/api/v1/family-invitations"), """
                {"inviteeEmail":"no-es-un-correo"}"""), farmer))
                .andExpect(status().isBadRequest());

        // The relative does not need an account yet to be invited.
        Integer invitationId = JsonPath.read(body(mvc.perform(auth(json(post("/api/v1/family-invitations"), """
                {"inviteeEmail":"futuro.familiar@example.com"}"""), farmer)).andExpect(status().isCreated())), "$.id");
        mvc.perform(auth(post("/api/v1/family-invitations/" + invitationId + "/acceptance"), intruder))
                .andExpect(status().isForbidden());
        mvc.perform(auth(get("/api/v1/family-invitations"), intruder))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        mvc.perform(auth(post("/api/v1/family-invitations/987654/acceptance"), intruder))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/family-invitations")).andExpect(status().isUnauthorized());
    }

    private void ageInvitation(Integer invitationId, int days) {
        jdbcTemplate.update(
                "UPDATE family_invitations SET created_at = created_at - make_interval(days => ?) WHERE id = ?",
                days, invitationId);
    }

    private void sendReading(Integer deviceId, String conductivity) throws Exception {
        String batch = """
                {"deviceId":%d,"readings":[{"rawConductivityDsM":%s,"compensatedConductivityDsM":%s,
                 "compensationFactor":1.0,"moisturePercentage":31.5,"temperatureCelsius":27.0,
                 "capturedAt":"2026-09-30T08:00:00"}]}""".formatted(deviceId, conductivity, conductivity);
        mvc.perform(json(post("/api/v1/soil-readings/batches"), batch).header("X-Edge-Api-Key", EDGE_KEY))
                .andExpect(status().isCreated());
    }

    private Integer plotOf(String token, Integer deviceId) throws Exception {
        return JsonPath.read(body(mvc.perform(auth(get("/api/v1/devices/" + deviceId), token))), "$.plotId");
    }

    private Integer setUpPlotWithDevice(String token, String plotName, String activationCode) throws Exception {
        String crops = body(mvc.perform(get("/api/v1/crops")).andExpect(status().isOk()));
        List<Integer> cropIds = JsonPath.read(crops, "$[?(@.commonName == 'Uva')].id");
        Integer plotId = createPlot(token, plotName);
        mvc.perform(auth(json(post("/api/v1/plots/" + plotId + "/crop"), """
                {"cropId":%d}""".formatted(cropIds.get(0))), token)).andExpect(status().isOk());
        String device = body(mvc.perform(auth(json(post("/api/v1/devices"), """
                {"activationCode":"%s"}""".formatted(activationCode)), token)).andExpect(status().isCreated()));
        Integer deviceId = JsonPath.read(device, "$.id");
        mvc.perform(auth(json(post("/api/v1/devices/" + deviceId + "/attachment"), """
                {"plotId":%d}""".formatted(plotId)), token)).andExpect(status().isOk());
        return deviceId;
    }

    private Integer createPlot(String farmerToken, String name) throws Exception {
        String farm = body(mvc.perform(auth(json(post("/api/v1/farms"), """
                {"name":"Fundo %s","department":"Piura","province":"Piura","district":"Castilla"}"""
                .formatted(name)), farmerToken)).andExpect(status().isCreated()));
        Integer farmId = JsonPath.read(farm, "$.id");
        String plot = body(mvc.perform(auth(json(post("/api/v1/plots"), """
                {"farmId":%d,"name":"%s","areaHectares":2.5,"latitude":-5.19,"longitude":-80.63}"""
                .formatted(farmId, name)), farmerToken)).andExpect(status().isCreated()));
        return JsonPath.read(plot, "$.id");
    }

    private String signUpAndSignIn(String email, String firstName, String lastName) throws Exception {
        mvc.perform(json(post("/api/v1/auth/signup"), """
                {"email":"%s","password":"Secreto123","firstName":"%s","lastName":"%s","role":"FARMER"}"""
                .formatted(email, firstName, lastName))).andExpect(status().isCreated());
        return signIn(email);
    }

    private String signUpAndSignInAdvisor(String email) throws Exception {
        mvc.perform(json(post("/api/v1/auth/signup"), """
                {"email":"%s","password":"Secreto123","firstName":"Mario","lastName":"Diaz","role":"ADVISOR",
                 "professionalLicenseNumber":"CIP-777777"}""".formatted(email))).andExpect(status().isCreated());
        return signIn(email);
    }

    private String signIn(String email) throws Exception {
        return JsonPath.read(body(mvc.perform(json(post("/api/v1/auth/signin"), """
                {"email":"%s","password":"Secreto123"}""".formatted(email)))), "$.token");
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String content) {
        return request.contentType(MediaType.APPLICATION_JSON).content(content);
    }

    private static MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request, String token) {
        return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }

    private static String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }
}
