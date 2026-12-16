package br.com.authenticator.bdd.steps;

import br.com.authenticator.bdd.ScenarioContext;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import lombok.AllArgsConstructor;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.is;

@AllArgsConstructor
public class AuthSteps {

    private final ScenarioContext ctx;

    // -------------------------------------------------------------------------
    // Registration
    // -------------------------------------------------------------------------

    @Given("a user is registered with email {string} and password {string}")
    public void aUserIsRegisteredWithEmailAndPassword(String email, String password) {
        given()
            .contentType(ContentType.JSON)
            .body("""
                    {"name":"Test User","email":"%s","password":"%s"}
                    """.formatted(email, password))
        .when()
            .post("/auth/register")
        .then()
            // 201 on first registration, 409 if the scenario re-registers — both are acceptable
            .statusCode(anyOf(
                    is(201),
                    is(409)
            ));
    }

    @When("I register with name {string}, email {string} and password {string}")
    public void iRegisterWithNameEmailAndPassword(String name, String email, String password) {
        ctx.setLastResponse(
            given()
                .contentType(ContentType.JSON)
                .body("""
                        {"name":"%s","email":"%s","password":"%s"}
                        """.formatted(name, email, password))
            .when()
                .post("/auth/register")
        );
    }

    // -------------------------------------------------------------------------
    // Login
    // -------------------------------------------------------------------------

    @Given("I am logged in as {string} with password {string}")
    public void iAmLoggedInAs(String email, String password) {
        Response response = given()
                .contentType(ContentType.JSON)
                .body("""
                        {"email":"%s","password":"%s"}
                        """.formatted(email, password))
                .when()
                .post("/auth/login");

        ctx.setAccessToken(response.jsonPath().getString("accessToken"));
        ctx.setRefreshToken(response.jsonPath().getString("refreshToken"));
    }

    @When("I log in with email {string} and password {string}")
    public void iLogInWithEmailAndPassword(String email, String password) {
        Response response = given()
                .contentType(ContentType.JSON)
                .body("""
                        {"email":"%s","password":"%s"}
                        """.formatted(email, password))
                .when()
                .post("/auth/login");

        ctx.setLastResponse(response);

        if (response.statusCode() == 200) {
            ctx.setAccessToken(response.jsonPath().getString("accessToken"));
            ctx.setRefreshToken(response.jsonPath().getString("refreshToken"));
        }
    }

    // -------------------------------------------------------------------------
    // Refresh
    // -------------------------------------------------------------------------

    @When("I refresh the token")
    public void iRefreshTheToken() {
        Response response = given()
                .contentType(ContentType.JSON)
                .body("""
                        {"refreshToken":"%s"}
                        """.formatted(ctx.getRefreshToken()))
                .when()
                .post("/auth/refresh");

        ctx.setLastResponse(response);

        if (response.statusCode() == 200) {
            ctx.setPreviousRefreshToken(ctx.getRefreshToken());
            ctx.setAccessToken(response.jsonPath().getString("accessToken"));
            ctx.setRefreshToken(response.jsonPath().getString("refreshToken"));
        }
    }

    @When("I try to refresh using the old refresh token")
    public void iTryToRefreshUsingTheOldRefreshToken() {
        ctx.setLastResponse(
            given()
                .contentType(ContentType.JSON)
                .body("""
                        {"refreshToken":"%s"}
                        """.formatted(ctx.getPreviousRefreshToken()))
                .when()
                .post("/auth/refresh")
        );
    }

    @When("I refresh using token {string}")
    public void iRefreshUsingToken(String rawToken) {
        ctx.setLastResponse(
            given()
                .contentType(ContentType.JSON)
                .body("""
                        {"refreshToken":"%s"}
                        """.formatted(rawToken))
                .when()
                .post("/auth/refresh")
        );
    }

    // -------------------------------------------------------------------------
    // Logout
    // -------------------------------------------------------------------------

    @When("I log out")
    public void iLogOut() {
        ctx.setLastResponse(
            given()
                .contentType(ContentType.JSON)
                .body("""
                        {"refreshToken":"%s"}
                        """.formatted(ctx.getRefreshToken()))
                .when()
                .post("/auth/logout")
        );
    }
}
