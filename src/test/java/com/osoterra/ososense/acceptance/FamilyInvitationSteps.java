package com.osoterra.ososense.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import io.cucumber.java.en.And;
import io.cucumber.java.en.But;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Steps of US14 (invite a family member to view the plots).
 */
public class FamilyInvitationSteps {

    private final ApiClient api;
    private final JdbcTemplate jdbcTemplate;
    private String farmerToken;
    private String relativeToken;
    private String relativeEmail;
    private Integer plotId;
    private Integer invitationId;

    public FamilyInvitationSteps(ApiClient api, JdbcTemplate jdbcTemplate) {
        this.api = api;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Given("a farmer with a plot and a registered relative")
    public void aFarmerWithAPlotAndARegisteredRelative() throws Exception {
        farmerToken = signUpAndSignIn("farmer-" + UUID.randomUUID() + "@example.com", "Carmen");
        relativeEmail = "relative-" + UUID.randomUUID() + "@example.com";
        relativeToken = signUpAndSignIn(relativeEmail, "Pablo");

        Integer farmId = JsonPath.read(api.postJson("/api/v1/farms", """
                {"name":"Fundo Familiar","department":"Lima","province":"Huaral","district":"Aucallama"}""",
                farmerToken).getContentAsString(), "$.id");
        plotId = JsonPath.read(api.postJson("/api/v1/plots", """
                {"farmId":%d,"name":"Lote Familiar","areaHectares":1.5,"latitude":-11.5,"longitude":-77.2}"""
                .formatted(farmId), farmerToken).getContentAsString(), "$.id");
    }

    @When("the farmer invites the relative by email")
    public void theFarmerInvitesTheRelativeByEmail() throws Exception {
        String invitation = api.postJson("/api/v1/family-invitations", """
                {"inviteeEmail":"%s"}""".formatted(relativeEmail), farmerToken).getContentAsString();
        assertThat(api.lastResponse().getStatus()).isEqualTo(201);
        assertThat(JsonPath.<String>read(invitation, "$.status")).isEqualTo("PENDING");
        invitationId = JsonPath.read(invitation, "$.id");
    }

    @Given("the farmer invited the relative {int} days ago")
    public void theFarmerInvitedTheRelativeDaysAgo(int days) throws Exception {
        theFarmerInvitesTheRelativeByEmail();
        jdbcTemplate.update(
                "UPDATE family_invitations SET created_at = created_at - make_interval(days => ?) WHERE id = ?",
                days, invitationId);
    }

    @When("the relative accepts the invitation")
    public void theRelativeAcceptsTheInvitation() throws Exception {
        api.postJson("/api/v1/family-invitations/" + invitationId + "/acceptance", "", relativeToken);
    }

    @Then("the relative sees the plot among the shared plots")
    public void theRelativeSeesThePlotAmongTheSharedPlots() throws Exception {
        String shared = api.getJson("/api/v1/shared-plots", relativeToken).getContentAsString();
        assertThat(api.lastResponse().getStatus()).isEqualTo(200);
        assertThat(JsonPath.<List<Integer>>read(shared, "$[*].id")).containsExactly(plotId);
    }

    @And("the relative can read the plot and its alerts")
    public void theRelativeCanReadThePlotAndItsAlerts() throws Exception {
        assertThat(api.getJson("/api/v1/plots/" + plotId, relativeToken).getStatus()).isEqualTo(200);
        assertThat(api.getJson("/api/v1/salinity-alerts?plotId=" + plotId, relativeToken).getStatus())
                .isEqualTo(200);
        assertThat(api.getJson("/api/v1/soil-readings?plotId=" + plotId, relativeToken).getStatus())
                .isEqualTo(200);
    }

    @But("the relative cannot change the plot")
    public void theRelativeCannotChangeThePlot() throws Exception {
        assertThat(api.postJson("/api/v1/plots/" + plotId + "/deactivation", "", relativeToken).getStatus())
                .isEqualTo(403);
    }

    @And("the body says the farmer must send a new invitation")
    public void theBodySaysTheFarmerMustSendANewInvitation() throws Exception {
        String message = JsonPath.read(api.lastResponse().getContentAsString(), "$.message");
        assertThat(message).contains("expired").contains("send you a new one");
    }

    @And("the relative cannot read the plot")
    public void theRelativeCannotReadThePlot() throws Exception {
        assertThat(api.getJson("/api/v1/plots/" + plotId, relativeToken).getStatus()).isEqualTo(403);
    }

    private String signUpAndSignIn(String email, String firstName) throws Exception {
        api.postJson("/api/v1/auth/signup", """
                {"email":"%s","password":"Secreto123","firstName":"%s","lastName":"Rios","role":"FARMER"}"""
                .formatted(email, firstName), null);
        return JsonPath.read(api.postJson("/api/v1/auth/signin", """
                {"email":"%s","password":"Secreto123"}""".formatted(email), null).getContentAsString(), "$.token");
    }
}
