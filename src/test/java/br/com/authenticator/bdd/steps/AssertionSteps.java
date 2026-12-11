package br.com.authenticator.bdd.steps;

import br.com.authenticator.bdd.ScenarioContext;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Then;
import lombok.AllArgsConstructor;

import static org.assertj.core.api.Assertions.assertThat;

@AllArgsConstructor
public class AssertionSteps {

    private final ScenarioContext ctx;

    // -------------------------------------------------------------------------
    // HTTP status
    // -------------------------------------------------------------------------

    @Then("the response status is {int}")
    public void theResponseStatusIs(int expectedStatus) {
        assertThat(ctx.getLastResponse().statusCode())
                .as("Expected HTTP status %d but got %d. Body: %s",
                        expectedStatus,
                        ctx.getLastResponse().statusCode(),
                        ctx.getLastResponse().getBody().asString())
                .isEqualTo(expectedStatus);
    }

    // -------------------------------------------------------------------------
    // User response assertions
    // -------------------------------------------------------------------------

    @And("the response contains a user with email {string} and name {string}")
    public void theResponseContainsAUserWithEmailAndName(String email, String name) {
        assertThat(ctx.getLastResponse().jsonPath().getString("email"))
                .as("User email").isEqualTo(email);
        assertThat(ctx.getLastResponse().jsonPath().getString("name"))
                .as("User name").isEqualTo(name);
    }

    @And("the response contains a user with email {string}")
    public void theResponseContainsAUserWithEmail(String email) {
        assertThat(ctx.getLastResponse().jsonPath().getString("email"))
                .as("User email").isEqualTo(email);
    }

    @And("the user has role {string}")
    public void theUserHasRole(String role) {
        assertThat(ctx.getLastResponse().jsonPath().getList("roles", String.class))
                .as("User roles").contains(role);
    }

    // -------------------------------------------------------------------------
    // Token response assertions
    // -------------------------------------------------------------------------

    @And("the response contains an access token")
    public void theResponseContainsAnAccessToken() {
        String accessToken = ctx.getLastResponse().jsonPath().getString("accessToken");
        assertThat(accessToken)
                .as("accessToken").isNotBlank();
    }

    @And("the response contains a refresh token")
    public void theResponseContainsARefreshToken() {
        String refreshToken = ctx.getLastResponse().jsonPath().getString("refreshToken");
        assertThat(refreshToken)
                .as("refreshToken").isNotBlank();
    }

    // -------------------------------------------------------------------------
    // Error response assertions
    // -------------------------------------------------------------------------

    @And("the response error code is {string}")
    public void theResponseErrorCodeIs(String expectedCode) {
        // DomainExceptions expose "code" field in ProblemDetail properties
        // e.g. {"status":409,"code":"COD-005",...}
        String actualCode = ctx.getLastResponse().jsonPath().getString("code");
        assertThat(actualCode)
                .as("Error code in response body").isEqualTo(expectedCode);
    }
}
