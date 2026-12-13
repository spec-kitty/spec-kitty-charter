package ai.speckitty.charter.deployable;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.packs.application.ConsistentRead;
import ai.speckitty.charter.packs.application.ServiceInfoQuery;
import jakarta.servlet.DispatcherType;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.boot.env.ConfigTreePropertySource;
import org.springframework.boot.support.SpringApplicationJsonEnvironmentPostProcessor;
import org.springframework.boot.test.context.assertj.AssertableApplicationContext;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.SimpleCommandLinePropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.env.SystemEnvironmentPropertySource;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/** How {@link GuardWiring} turns the token configuration into the registered guard, and what it refuses to start on. */
@ExtendWith(OutputCaptureExtension.class)
class GuardWiringTest {

    private static final String TOKEN = "0123456789abcdef0123456789abcdef0123";
    private static final String CONTAINER = "spring.profiles.active=container";
    private static final String HOSTS = "charter.container.allowed-hosts=charter.internal";

    @Configuration(proxyBeanMethods = false)
    static class Surroundings {
        @Bean
        ServiceInfoQuery serviceInfoQuery() {
            return new ServiceInfoQuery("wt-1", new ConsistentRead(() -> "sha256:" + "0".repeat(64)));
        }

        @Bean
        ObjectMapper objectMapper() {
            return JsonMapper.builder().build();
        }
    }

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(Surroundings.class, ContainerWiring.class, GuardWiring.class);

    private static FilterRegistrationBean<?> registration(AssertableApplicationContext context) {
        assertThat(context).hasNotFailed().hasSingleBean(FilterRegistrationBean.class);
        return context.getBean(FilterRegistrationBean.class);
    }

    private static int statusOf(FilterRegistrationBean<?> registration, MockHttpServletRequest request)
            throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();
        registration.getFilter().doFilter(request, response, chain);
        return chain.getRequest() == null ? response.getStatus() : 200;
    }

    private static MockHttpServletRequest request(String authorization) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/info");
        request.setServerName("localhost");
        if (authorization != null) {
            request.addHeader("Authorization", authorization);
        }
        return request;
    }

    private static void assertRefusedWithoutTheToken(AssertableApplicationContext context, CapturedOutput output) {
        assertThat(context).hasFailed();
        assertThat(context.getStartupFailure()).rootCause().hasMessageContaining("charter.token");
        assertThat(rootMessages(context.getStartupFailure())).doesNotContain(TOKEN);
        assertThat(output.getAll()).doesNotContain(TOKEN);
    }

    private static String failureText(AssertableApplicationContext context) {
        assertThat(context).hasFailed();
        return rootMessages(context.getStartupFailure());
    }

    private static String rootMessages(Throwable failure) {
        StringBuilder all = new StringBuilder();
        for (Throwable t = failure; t != null; t = t.getCause()) {
            all.append(t.getMessage()).append('\n');
        }
        return all.toString();
    }

    @Test
    void aConfiguredTokenRegistersTheGuardAtHighestPrecedenceForRequestDispatchesOnly() {
        runner.withPropertyValues("charter.token=" + TOKEN).run(context -> {
            FilterRegistrationBean<?> registration = registration(context);
            assertThat(registration.getOrder()).isEqualTo(Ordered.HIGHEST_PRECEDENCE);
            assertThat(registration.determineDispatcherTypes()).isEqualTo(EnumSet.of(DispatcherType.REQUEST));
            assertThat(registration.getUrlPatterns()).containsExactly("/*");
            assertThat(registration.isEnabled()).isTrue();
            assertThat(registration.getFilter()).isInstanceOf(ai.speckitty.charter.packs.infra.api.WorktreeGuard.class);
        });
    }

    @Test
    void theRegisteredGuardEnforcesTheConfiguredToken() {
        runner.withPropertyValues("charter.token=" + TOKEN).run(context -> {
            FilterRegistrationBean<?> registration = registration(context);
            assertThat(statusOf(registration, request("Bearer " + TOKEN))).isEqualTo(200);
            assertThat(statusOf(registration, request(null))).isEqualTo(401);
            assertThat(statusOf(registration, request("Bearer " + TOKEN + "x"))).isEqualTo(401);
        });
    }

    private static final String READER = "reader-token-reader-token-reader-token-01";
    private static final String READER_DIGEST = ai.speckitty.charter.testfixtures.TokenDigests.sha256Hex(READER);

    @Test
    void aConfiguredScopedTokenPassesOnItsScopesAndIsRefusedOnAnyOther() {
        runner.withPropertyValues(
                        "charter.token=" + TOKEN,
                        "charter.scoped-tokens=reader sha256:" + READER_DIGEST + " offering:read activation:read")
                .run(context -> {
                    FilterRegistrationBean<?> registration = registration(context);
                    assertThat(statusOf(registration, request("Bearer " + READER)))
                            .isEqualTo(200);
                    MockHttpServletRequest publish = request("Bearer " + READER);
                    publish.setMethod("PUT");
                    publish.setRequestURI("/api/v1/packs/acme");
                    assertThat(statusOf(registration, publish)).isEqualTo(403);
                    MockHttpServletRequest local = request("Bearer " + TOKEN);
                    local.setMethod("PUT");
                    local.setRequestURI("/api/v1/packs/acme");
                    assertThat(statusOf(registration, local)).isEqualTo(200);
                });
    }

    @Test
    void aRefusedEntryOfTheScopedTokenListRefusesTheStartAndNamesTheEntry(CapturedOutput output) {
        runner.withPropertyValues(
                        "charter.token=" + TOKEN,
                        "charter.scoped-tokens=reader sha256:" + READER_DIGEST + " offering:write")
                .run(context -> {
                    assertThat(failureText(context))
                            .contains("charter.scoped-tokens: entry 1 (reader) is refused: the scope offering:write is"
                                    + " unknown")
                            .doesNotContain(READER_DIGEST);
                    assertThat(output.getAll()).doesNotContain(READER_DIGEST).doesNotContain(TOKEN);
                });
    }

    @Test
    void aScopedTokenListGivenAsAListRefusesTheStartInsteadOfBeingIgnored() {
        String entry = "reader sha256:" + READER_DIGEST + " offering:read";
        runner.withPropertyValues("charter.token=" + TOKEN, "charter.scoped-tokens[0]=" + entry)
                .run(context -> assertThat(failureText(context))
                        .contains("charter.scoped-tokens must be one text, not a list or a map")
                        .doesNotContain(READER_DIGEST));
        runner.withPropertyValues("charter.token=" + TOKEN)
                .withInitializer(context -> {
                    context.getEnvironment()
                            .getPropertySources()
                            .addFirst(new SystemEnvironmentPropertySource(
                                    "test-environment", Map.of("CHARTER_SCOPEDTOKENS_0", entry)));
                    ConfigurationPropertySources.attach(context.getEnvironment());
                })
                .run(context -> assertThat(failureText(context)).contains("charter.scoped-tokens must be one text"));
    }

    @Test
    void aScopedTokenListWithoutTheTokenRefusesTheStartEvenUnderTheDevelopmentFlag() {
        runner.withPropertyValues(
                        "charter.insecure-no-token=true",
                        "charter.scoped-tokens=reader sha256:" + READER_DIGEST + " offering:read")
                .run(context -> assertThat(failureText(context)).contains("charter.scoped-tokens needs charter.token"));
    }

    @Test
    void aTokenOfExactlyThirtyTwoCharactersIsAccepted() {
        runner.withPropertyValues("charter.token=" + "a".repeat(32))
                .run(context -> assertThat(registration(context)).isNotNull());
    }

    @Test
    void aBlankTokenRefusesTheStart(CapturedOutput output) {
        runner.withPropertyValues("charter.token=").run(context -> {
            assertThat(context).hasFailed();
            assertThat(context.getStartupFailure()).rootCause().hasMessageContaining("charter.token");
        });
        runner.withPropertyValues("charter.token=" + " ".repeat(40))
                .run(context -> assertThat(context).hasFailed());
        assertThat(output.getAll()).doesNotContain(TOKEN);
    }

    @Test
    void aBlankTokenRefusesTheStartEvenWithTheDevelopmentFlag() {
        runner.withPropertyValues("charter.token=", "charter.insecure-no-token=true")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void aTokenShorterThanThirtyTwoCharactersRefusesTheStart(CapturedOutput output) {
        String shortToken = "a".repeat(31);
        runner.withPropertyValues("charter.token=" + shortToken).run(context -> {
            assertThat(context).hasFailed();
            assertThat(context.getStartupFailure()).rootCause().hasMessageContaining("32");
            assertThat(rootMessages(context.getStartupFailure())).doesNotContain(shortToken);
        });
        assertThat(output.getAll()).doesNotContain(shortToken);
    }

    @Test
    void aTokenFromASystemPropertyRefusesTheStart(CapturedOutput output) {
        runner.withSystemProperties("charter.token=" + TOKEN)
                .run(context -> assertRefusedWithoutTheToken(context, output));
    }

    @Test
    void aTokenFromASystemPropertyInAnotherSpellingRefusesTheStart(CapturedOutput output) {
        runner.withSystemProperties("CHARTER_TOKEN=" + TOKEN)
                .run(context -> assertRefusedWithoutTheToken(context, output));
        runner.withSystemProperties("charter.TOKEN=" + TOKEN)
                .run(context -> assertRefusedWithoutTheToken(context, output));
    }

    @Test
    void aTokenFromTheCommandLineRefusesTheStart(CapturedOutput output) {
        runner.withInitializer(context -> context.getEnvironment()
                        .getPropertySources()
                        .addFirst(new SimpleCommandLinePropertySource("--charter.token=" + TOKEN)))
                .run(context -> assertRefusedWithoutTheToken(context, output));
    }

    @Test
    void aSystemPropertyTokenIsRefusedEvenWhenTheEnvironmentHoldsAValidOne(CapturedOutput output) {
        runner.withSystemProperties("charter.token=" + "b".repeat(40))
                .withInitializer(context -> context.getEnvironment()
                        .getPropertySources()
                        .addLast(new SystemEnvironmentPropertySource(
                                "test-environment", Map.of("CHARTER_TOKEN", TOKEN))))
                .run(context -> assertRefusedWithoutTheToken(context, output));
    }

    private static final String JSON_TOKEN = "{\"charter\":{\"token\":\"" + TOKEN + "\"}}";

    /** {@code ApplicationContextRunner} runs no environment post-processors, so the JSON unpacking is run here. */
    private static void unpackApplicationJson(org.springframework.context.ConfigurableApplicationContext context) {
        new SpringApplicationJsonEnvironmentPostProcessor()
                .postProcessEnvironment(context.getEnvironment(), new SpringApplication());
    }

    @Test
    void aTokenFromSpringApplicationJsonInASystemPropertyRefusesTheStart(CapturedOutput output) {
        runner.withSystemProperties("spring.application.json=" + JSON_TOKEN)
                .withInitializer(GuardWiringTest::unpackApplicationJson)
                .run(context -> assertRefusedWithoutTheToken(context, output));
        runner.withSystemProperties("spring.application.json={\"charter.TOKEN\":\"" + TOKEN + "\"}")
                .withInitializer(GuardWiringTest::unpackApplicationJson)
                .run(context -> assertRefusedWithoutTheToken(context, output));
    }

    private static String tokenJson(String charterMembers) {
        return "{\"charter\":{" + charterMembers + "}}";
    }

    /** Each is JSON Boot unpacks to {@code charter.token}: the bare key, then shapes where it is not first. */
    static java.util.stream.Stream<String> jsonThatBindsTheToken() {
        String quoted = "\"" + TOKEN + "\"";
        return java.util.stream.Stream.of(
                tokenJson("\"token\":" + quoted),
                tokenJson("\"worktree-id\":\"wt\",\"token\":" + quoted),
                tokenJson("\"token\":" + quoted + ",\"worktree-id\":\"wt\""),
                tokenJson("\"worktree-id\":\"wt\",\"to\\u006ben\":" + quoted),
                tokenJson("\"worktree-id\":\"wt\",\"Token\":" + quoted),
                "{\"other\":1,\"charter.token\":" + quoted + "}",
                "{\"other\":{\"x\":[1,2]},\"charter\":{\"TOKEN\":" + quoted + "}}");
    }

    @ParameterizedTest
    @MethodSource("jsonThatBindsTheToken")
    void aTokenInAnyJsonOnTheCommandLineRefusesTheStart(String json, CapturedOutput output) {
        runner.withInitializer(context -> {
                    context.getEnvironment()
                            .getPropertySources()
                            .addFirst(new SimpleCommandLinePropertySource("--spring.application.json=" + json));
                    unpackApplicationJson(context);
                })
                .run(context -> assertRefusedWithoutTheToken(context, output));
    }

    @Test
    void aTokenNestedAsToKenInJsonOnTheCommandLineIsRefusedToo(CapturedOutput output) {
        // Boot does not bind charter.to.ken to charter.token, but the refusal does not depend on that.
        String json = tokenJson("\"worktree-id\":\"wt\",\"to\":{\"ken\":\"" + TOKEN + "\"}");
        runner.withInitializer(context -> {
                    context.getEnvironment()
                            .getPropertySources()
                            .addFirst(new SimpleCommandLinePropertySource("--spring.application.json=" + json));
                    unpackApplicationJson(context);
                })
                .run(context -> assertRefusedWithoutTheToken(context, output));
    }

    @ParameterizedTest
    @MethodSource("jsonThatBindsTheToken")
    void aTokenInAnyJsonInASystemPropertyRefusesTheStart(String json, CapturedOutput output) {
        runner.withSystemProperties("spring.application.json=" + json)
                .withInitializer(GuardWiringTest::unpackApplicationJson)
                .run(context -> assertRefusedWithoutTheToken(context, output));
    }

    @ParameterizedTest
    @MethodSource("jsonThatBindsTheToken")
    void aTokenInAnyJsonInTheEnvironmentIsAccepted(String json) {
        runner.withInitializer(context -> {
                    context.getEnvironment()
                            .getPropertySources()
                            .addLast(new SystemEnvironmentPropertySource(
                                    "test-environment", Map.of("SPRING_APPLICATION_JSON", json)));
                    unpackApplicationJson(context);
                })
                .run(context -> assertThat(statusOf(registration(context), request("Bearer " + TOKEN)))
                        .isEqualTo(200));
    }

    @Test
    void jsonOnTheCommandLineThatDoesNotNameTheTokenDoesNotStopAnEnvironmentToken() {
        runner.withInitializer(context -> {
                    context.getEnvironment()
                            .getPropertySources()
                            .addFirst(new SimpleCommandLinePropertySource(
                                    "--spring.application.json={\"charter\":{\"worktree-id\":\"wt\"}}"));
                    context.getEnvironment()
                            .getPropertySources()
                            .addLast(new SystemEnvironmentPropertySource(
                                    "test-environment", Map.of("CHARTER_TOKEN", TOKEN)));
                    unpackApplicationJson(context);
                })
                .run(context -> assertThat(statusOf(registration(context), request("Bearer " + TOKEN)))
                        .isEqualTo(200));
    }

    @Test
    void aTokenFromSpringApplicationJsonInTheEnvironmentIsAccepted() {
        runner.withInitializer(context -> {
                    context.getEnvironment()
                            .getPropertySources()
                            .addLast(new SystemEnvironmentPropertySource(
                                    "test-environment", Map.of("SPRING_APPLICATION_JSON", JSON_TOKEN)));
                    unpackApplicationJson(context);
                })
                .run(context -> assertThat(statusOf(registration(context), request("Bearer " + TOKEN)))
                        .isEqualTo(200));
    }

    @Test
    void aTokenFromTheEnvironmentIsAccepted() {
        runner.withInitializer(context -> context.getEnvironment()
                        .getPropertySources()
                        .addLast(new SystemEnvironmentPropertySource(
                                "test-environment", Map.of("CHARTER_TOKEN", TOKEN))))
                .run(context -> assertThat(statusOf(registration(context), request(null)))
                        .isEqualTo(401));
    }

    // #121: the environment holds a placeholder and the real value is given where other processes can read it. The
    // placeholder resolves from the command line, a system property or JSON unpacked from either, so the token sits in
    // /proc/<pid>/cmdline although the environment route was used.

    private static SystemEnvironmentPropertySource placeholderInTheEnvironment(String placeholder) {
        return new SystemEnvironmentPropertySource("test-environment", Map.of("CHARTER_TOKEN", placeholder));
    }

    @Test
    void aPlaceholderInTheEnvironmentResolvedFromTheCommandLineRefusesTheStart(CapturedOutput output) {
        runner.withInitializer(context -> {
                    context.getEnvironment()
                            .getPropertySources()
                            .addFirst(new SimpleCommandLinePropertySource("--x=" + TOKEN));
                    context.getEnvironment().getPropertySources().addLast(placeholderInTheEnvironment("${x}"));
                })
                .run(context -> {
                    assertRefusedWithoutTheToken(context, output);
                    assertThat(failureText(context)).contains("placeholder");
                });
    }

    @Test
    void aPlaceholderWithADefaultInTheEnvironmentRefusesTheStartEvenWhenNothingResolvesIt(CapturedOutput output) {
        runner.withInitializer(context -> context.getEnvironment()
                        .getPropertySources()
                        .addLast(placeholderInTheEnvironment("${x:" + TOKEN + "}")))
                .run(context -> {
                    assertRefusedWithoutTheToken(context, output);
                    assertThat(failureText(context)).contains("placeholder");
                });
    }

    @Test
    void aPlaceholderInTheEnvironmentUnderARelaxedSpellingRefusesTheStart(CapturedOutput output) {
        // CHARTER_TOKEN binds charter.token through Boot's relaxed-name source, which a SpringApplication attaches at
        // every start and the runner does not.
        runner.withSystemProperties("x=" + TOKEN)
                .withInitializer(context -> {
                    context.getEnvironment()
                            .getPropertySources()
                            .replace(
                                    StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME,
                                    new SystemEnvironmentPropertySource(
                                            StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME,
                                            Map.of("CHARTER_TOKEN", "${x}")));
                    ConfigurationPropertySources.attach(context.getEnvironment());
                })
                .run(context -> {
                    assertRefusedWithoutTheToken(context, output);
                    assertThat(failureText(context)).contains("placeholder");
                });
    }

    @Test
    void aPlaceholderInAMountedTokenFileRefusesTheStart(@TempDir Path secrets, CapturedOutput output) throws Exception {
        Files.writeString(secrets.resolve("charter.token"), "${x}");
        runner.withSystemProperties("x=" + TOKEN)
                .withInitializer(context -> context.getEnvironment()
                        .getPropertySources()
                        .addLast(new ConfigTreePropertySource("test-secrets", secrets)))
                .run(context -> {
                    assertRefusedWithoutTheToken(context, output);
                    assertThat(failureText(context)).contains("placeholder");
                });
    }

    @Test
    void aPlaceholderShadowedByALiteralTokenInAHigherSourceStillRefusesTheStart(CapturedOutput output) {
        // Which source wins depends on whether Boot's relaxed-name source is attached; a placeholder anywhere is
        // refused.
        runner.withInitializer(context -> {
                    context.getEnvironment()
                            .getPropertySources()
                            .addFirst(new MapPropertySource("a-config-file", Map.of("charter.token", TOKEN)));
                    context.getEnvironment().getPropertySources().addLast(placeholderInTheEnvironment("${x}"));
                })
                .run(context -> {
                    assertRefusedWithoutTheToken(context, output);
                    assertThat(failureText(context)).contains("placeholder");
                });
    }

    @Test
    void aTokenFromAMountedTokenFileIsAccepted(@TempDir Path secrets) throws Exception {
        Files.writeString(secrets.resolve("charter.token"), TOKEN);
        runner.withInitializer(context -> context.getEnvironment()
                        .getPropertySources()
                        .addLast(new ConfigTreePropertySource("test-secrets", secrets)))
                .run(context -> assertThat(statusOf(registration(context), request("Bearer " + TOKEN)))
                        .isEqualTo(200));
    }

    @Test
    void aTokenFromAnotherPropertySourceIsAccepted() {
        runner.withInitializer(context -> context.getEnvironment()
                        .getPropertySources()
                        .addFirst(new MapPropertySource("a-config-file", Map.of("charter.token", TOKEN))))
                .run(context -> assertThat(statusOf(registration(context), request("Bearer " + TOKEN)))
                        .isEqualTo(200));
    }

    @Test
    void noTokenWithoutTheDevelopmentFlagRefusesTheStart() {
        runner.run(context -> {
            assertThat(context).hasFailed();
            assertThat(context.getStartupFailure()).rootCause().hasMessageContaining("charter.token");
        });
    }

    @Test
    void theFlagSetToAnythingButTrueDoesNotAllowStartingWithoutAToken() {
        runner.withPropertyValues("charter.insecure-no-token=false")
                .run(context -> assertThat(context).hasFailed());
        runner.withPropertyValues("charter.insecure-no-token=yes-please")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void theDevelopmentFlagStartsWithoutATokenAndWarnsAtEveryStart(CapturedOutput output) {
        for (int start = 1; start <= 2; start++) {
            runner.withPropertyValues("charter.insecure-no-token=true")
                    .run(context -> assertThat(statusOf(registration(context), request(null)))
                            .isEqualTo(200));
            assertThat(output.getAll()).as("start %d", start).containsSubsequence("WARN", "charter.insecure-no-token");
            assertThat(countOf(output.getAll(), "charter.insecure-no-token")).isEqualTo(start);
        }
    }

    @Test
    void theBrowserChecksAreOnEvenWithTheDevelopmentFlag() {
        runner.withPropertyValues("charter.insecure-no-token=true").run(context -> {
            FilterRegistrationBean<?> registration = registration(context);
            MockHttpServletRequest origin = request(null);
            origin.addHeader("Origin", "https://evil.example");
            assertThat(statusOf(registration, origin)).isEqualTo(403);
            MockHttpServletRequest rebound = request(null);
            rebound.addHeader("Host", "attacker.example");
            rebound.setServerName("attacker.example");
            assertThat(statusOf(registration, rebound)).isEqualTo(403);
        });
    }

    @Test
    void aTokenBeatsTheDevelopmentFlag() {
        runner.withPropertyValues("charter.token=" + TOKEN, "charter.insecure-no-token=true")
                .run(context -> {
                    FilterRegistrationBean<?> registration = registration(context);
                    assertThat(statusOf(registration, request(null))).isEqualTo(401);
                    assertThat(statusOf(registration, request("Bearer " + TOKEN)))
                            .isEqualTo(200);
                });
    }

    @Test
    void theTokenIsNeverLoggedWhateverTheStart(CapturedOutput output) {
        runner.withPropertyValues("charter.token=" + TOKEN).run(context -> registration(context));
        runner.withPropertyValues("charter.token=" + TOKEN, "charter.insecure-no-token=true")
                .run(context -> registration(context));
        assertThat(output.getAll()).doesNotContain(TOKEN);
    }

    // Under the container profile the refusals say where a container's token goes (ADR-0041 decision 3); without
    // it they are the local daemon's, as before.

    @Test
    void withoutTheProfileTheRefusalsAreTheLocalDaemonsWordForWord() {
        runner.run(context -> assertThat(context.getStartupFailure())
                .rootCause()
                .hasMessage("charter.token is required: set CHARTER_TOKEN in the environment (for"
                        + " development only, charter.insecure-no-token=true starts the service without one)"));
        runner.withPropertyValues("charter.token=")
                .run(context -> assertThat(context.getStartupFailure())
                        .rootCause()
                        .hasMessage("charter.token is blank; it must be at least 32 characters"));
        runner.withInitializer(context -> context.getEnvironment()
                        .getPropertySources()
                        .addFirst(new SimpleCommandLinePropertySource("--charter.token=" + TOKEN)))
                .run(context -> assertThat(context.getStartupFailure())
                        .rootCause()
                        .hasMessage("charter.token must come from the environment (CHARTER_TOKEN),"
                                + " not from the command line or a system property, where other processes can read"
                                + " it"));
    }

    @Test
    void underTheContainerProfileTheMissingTokenRefusalNamesTheEnvVarAndTheMountedFile() {
        runner.withPropertyValues(CONTAINER, HOSTS)
                .run(context -> assertThat(failureText(context))
                        .contains("CHARTER_TOKEN")
                        .contains("/run/secrets/charter.token")
                        .doesNotContain("charter.insecure-no-token"));
    }

    @Test
    void underTheContainerProfileTheRefusalNamesTheConfiguredSecretsDirectory() {
        runner.withPropertyValues(CONTAINER, HOSTS, "charter.container.secrets-dir=/srv/secrets/")
                .run(context -> assertThat(failureText(context))
                        .contains("/srv/secrets/charter.token")
                        .doesNotContain("/run/secrets"));
    }

    @Test
    void underTheContainerProfileATokenFromTheCommandLineIsRefusedNamingBothAcceptedForms(CapturedOutput output) {
        runner.withPropertyValues(CONTAINER, HOSTS)
                .withInitializer(context -> context.getEnvironment()
                        .getPropertySources()
                        .addFirst(new SimpleCommandLinePropertySource("--charter.token=" + TOKEN)))
                .run(context -> {
                    assertThat(failureText(context))
                            .contains("not from the command line")
                            .contains("CHARTER_TOKEN")
                            .contains("/run/secrets/charter.token");
                    assertRefusedWithoutTheToken(context, output);
                });
    }

    @Test
    void underTheContainerProfileABlankTokenSaysAnEmptyEnvVarHidesTheMountedFile() {
        runner.withPropertyValues(CONTAINER, HOSTS)
                .withInitializer(context -> context.getEnvironment()
                        .getPropertySources()
                        .addLast(new SystemEnvironmentPropertySource("test-environment", Map.of("CHARTER_TOKEN", ""))))
                .run(context -> assertThat(failureText(context))
                        .contains("charter.token is blank")
                        .contains("an empty CHARTER_TOKEN hides"));
    }

    private static int countOf(String text, String needle) {
        int count = 0;
        for (int at = text.indexOf(needle); at >= 0; at = text.indexOf(needle, at + 1)) {
            count++;
        }
        return count;
    }

    // The guard's policy follows the profile (ADR-0041 decisions 6 and 7; issue #268).

    private static MockHttpServletRequest at(String uri, String host, String authorization) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", uri);
        request.setRequestURI(uri);
        request.addHeader("Host", host);
        if (authorization != null) {
            request.addHeader("Authorization", authorization);
        }
        return request;
    }

    @Test
    void underTheContainerProfileTheGuardAcceptsTheConfiguredHostsOnly() {
        runner.withPropertyValues(CONTAINER, HOSTS, "charter.token=" + TOKEN).run(context -> {
            FilterRegistrationBean<?> registration = registration(context);
            assertThat(statusOf(registration, at("/api/v1/info", "charter.internal:8080", "Bearer " + TOKEN)))
                    .isEqualTo(200);
            assertThat(statusOf(registration, at("/api/v1/info", "localhost", "Bearer " + TOKEN)))
                    .isEqualTo(403);
            assertThat(statusOf(registration, at("/api/v1/info", "charter.internal", null)))
                    .isEqualTo(401);
        });
    }

    @Test
    void underTheContainerProfileOnlyTheHealthCheckPassesWithoutTheToken() {
        runner.withPropertyValues(CONTAINER, HOSTS, "charter.token=" + TOKEN).run(context -> {
            FilterRegistrationBean<?> registration = registration(context);
            assertThat(statusOf(registration, at("/actuator/health", "charter.internal", null)))
                    .isEqualTo(200);
            assertThat(statusOf(registration, at("/actuator/health/", "charter.internal", null)))
                    .isEqualTo(401);
            assertThat(statusOf(registration, at("/actuator/env", "charter.internal", null)))
                    .isEqualTo(401);
            assertThat(statusOf(registration, at("/actuator/health", "attacker.example", null)))
                    .isEqualTo(403);
        });
    }

    @Test
    void withoutTheProfileAConfiguredHostIsForbiddenAndHealthNeedsTheToken() {
        runner.withPropertyValues(HOSTS, "charter.token=" + TOKEN).run(context -> {
            FilterRegistrationBean<?> registration = registration(context);
            assertThat(statusOf(registration, at("/api/v1/info", "charter.internal", "Bearer " + TOKEN)))
                    .isEqualTo(403);
            assertThat(statusOf(registration, at("/actuator/health", "localhost", null)))
                    .isEqualTo(401);
            assertThat(statusOf(registration, at("/actuator/health", "localhost", "Bearer " + TOKEN)))
                    .isEqualTo(200);
        });
    }
}
