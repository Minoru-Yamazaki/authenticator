package br.com.authenticator.bdd;

import org.junit.platform.suite.api.ConfigurationParameter;
import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectClasspathResource;
import org.junit.platform.suite.api.Suite;

import static io.cucumber.junit.platform.engine.Constants.*;

/**
 * JUnit Platform Suite that launches all Cucumber scenarios.
 *
 * Run with: {@code mvn test -Dtest=CucumberSuite}
 */
@Suite
@IncludeEngines("cucumber")
@SelectClasspathResource("features")
@ConfigurationParameter(key = GLUE_PROPERTY_NAME, value = "br.com.authenticator.bdd")
@ConfigurationParameter(key = PLUGIN_PROPERTY_NAME, value =
        "pretty,html:target/cucumber-reports/report.html,json:target/cucumber-reports/report.json")
public class CucumberSuite {
    // Entry point — no methods needed
}
