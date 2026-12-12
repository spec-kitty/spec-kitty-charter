package ai.speckitty.charter.deployable.bdd;

import static org.assertj.core.api.Assertions.assertThat;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.util.Map;

/**
 * The steps that decide what a request sends for the guard: no token, one of the suite's scoped tokens
 * ({@link ScenarioTokens}), another {@code Authorization} header or a browser header. Every other request of the suite
 * carries the suite's token, which {@code ScenarioHttp} adds, or the token a scenario chose with
 * {@code I use the token}.
 * In an {@code Authorization} or header value, {@code {token}} stands for that token.
 */
public class SecuritySteps {

    private static final String TOKEN = "{token}";

    private final ScenarioHttp http;

    public SecuritySteps(ScenarioHttp http) {
        this.http = http;
    }

    @Given("I use the token {string}")
    public void useToken(String name) {
        http.useToken(ScenarioTokens.token(name));
    }

    @When("I {word} {string} with the token {string}")
    public void withToken(String method, String path, String name) throws Exception {
        http.perform(method, path, Map.of(), null, ScenarioTokens.token(name));
    }

    @When("I {word} {string} with the token {string} and the header {string}: {string}")
    public void withTokenAndHeader(String method, String path, String name, String header, String value)
            throws Exception {
        http.perform(method, path, Map.of(header, value), null, ScenarioTokens.token(name));
    }

    @When("I {word} {string} without a token")
    public void withoutToken(String method, String path) throws Exception {
        http.perform(method, path, Map.of(), null, null);
    }

    @When("I {word} {string} with the header {string}: {string}")
    public void withHeader(String method, String path, String name, String value) throws Exception {
        http.perform(method, path, Map.of(name, expand(value)), null);
    }

    @When("I {word} {string} with the Authorization {string}")
    public void withAuthorization(String method, String path, String value) throws Exception {
        http.perform(method, path, Map.of("Authorization", expand(value)), null);
    }

    @When("I {word} {string} without a token and with the header {string}: {string}")
    public void withoutTokenWithHeader(String method, String path, String name, String value) throws Exception {
        http.perform(method, path, Map.of(name, expand(value)), null, null);
    }

    @When("I {word} {string} with the headers {string}: {string} and {string}: {string}")
    public void withHeaders(
            String method, String path, String first, String firstValue, String second, String secondValue)
            throws Exception {
        http.perform(method, path, Map.of(first, expand(firstValue), second, expand(secondValue)), null);
    }

    @Then("the response asks for the scope {string}")
    public void asksForScope(String scope) {
        assertThat(http.response().getHeaders("WWW-Authenticate"))
                .containsExactly("Bearer error=\"insufficient_scope\", scope=\"" + scope + "\"");
    }

    private String expand(String value) {
        return value.replace(TOKEN, http.bearer());
    }
}
