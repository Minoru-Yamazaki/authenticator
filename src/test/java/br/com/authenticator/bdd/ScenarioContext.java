package br.com.authenticator.bdd;

import io.cucumber.spring.ScenarioScope;
import io.restassured.response.Response;
import lombok.Getter;
import lombok.Setter;
import org.springframework.stereotype.Component;

/**
 * Holds per-scenario state shared across step definition classes.
 * Scoped to a single Cucumber scenario via {@code @ScenarioScope}.
 */
@Component
@ScenarioScope
@Getter
@Setter
public class ScenarioContext {

    private Response lastResponse;
    private String accessToken;
    private String refreshToken;
    private String previousRefreshToken;
}
