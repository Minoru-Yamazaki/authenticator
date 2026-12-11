package br.com.authenticator.bdd.steps;

import br.com.authenticator.bdd.ScenarioContext;
import io.cucumber.java.en.When;
import lombok.AllArgsConstructor;

import static io.restassured.RestAssured.given;

@AllArgsConstructor
public class UserSteps {

    private final ScenarioContext ctx;

    @When("I request my profile")
    public void iRequestMyProfile() {
        ctx.setLastResponse(
            given()
                .header("Authorization", "Bearer " + ctx.getAccessToken())
            .when()
                .get("/users/user")
        );
    }

    @When("I request my profile without authentication")
    public void iRequestMyProfileWithoutAuthentication() {
        ctx.setLastResponse(
            given()
            .when()
                .get("/users/user")
        );
    }

    @When("I request my profile with token {string}")
    public void iRequestMyProfileWithToken(String authHeader) {
        ctx.setLastResponse(
            given()
                .header("Authorization", authHeader)
            .when()
                .get("/users/user")
        );
    }
}
