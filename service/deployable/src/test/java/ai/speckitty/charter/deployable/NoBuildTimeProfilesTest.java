package ai.speckitty.charter.deployable;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMethods;
import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.domain.JavaClasses;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Profile;

/**
 * The service's beans do not depend on the active profile. A bean gated by {@code @Profile} is left out of the context
 * when its profile is not active, so the {@code container} profile's checks (ADR-0041) would exist only if the bean
 * definition said so, and a gate that missed would fail open. The beans are always registered and read the profile at
 * run time instead, with {@code Environment.matchesProfiles}, deciding for themselves whether they apply.
 */
class NoBuildTimeProfilesTest {

    private static final JavaClasses SERVICE = ServiceClasses.main();

    @Test
    void noServiceClassIsGatedByAProfile() {
        noClasses()
                .should()
                .beAnnotatedWith(Profile.class)
                .because("a profile is read at run time, so the container checks are always registered (ADR-0041)")
                .check(SERVICE);
    }

    @Test
    void noServiceBeanMethodIsGatedByAProfile() {
        noMethods()
                .should()
                .beAnnotatedWith(Profile.class)
                .because("a profile is read at run time, so the container checks are always registered (ADR-0041)")
                .check(SERVICE);
    }

    /**
     * The container wiring registers the same beans whether or not the profile is active, so one build serves both
     * starts and the profile's checks are present in each.
     */
    @Test
    void theContainerWiringRegistersTheSameBeansWithAndWithoutTheProfile(@TempDir Path root) {
        ApplicationContextRunner runner = new ApplicationContextRunner()
                .withUserConfiguration(ContainerWiring.class, ContainerStartupCheck.class)
                .withPropertyValues(
                        "server.port=8080",
                        "charter.config-root=" + root,
                        "charter.container.secrets-dir=" + root.resolve("secrets"),
                        "charter.container.allowed-hosts=charter.example.org");
        List<String> without = beanNames(runner);
        List<String> with =
                beanNames(runner.withPropertyValues("spring.profiles.active=" + ContainerProperties.PROFILE));
        assertThat(with).isEqualTo(without).contains("containerWiring", "containerStartupCheck");
    }

    private static List<String> beanNames(ApplicationContextRunner runner) {
        String[][] names = new String[1][];
        runner.run(context -> {
            assertThat(context).hasNotFailed();
            names[0] = context.getBeanDefinitionNames();
        });
        return Arrays.stream(names[0]).sorted().toList();
    }
}
