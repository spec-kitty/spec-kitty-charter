package ai.speckitty.charter.packs.infra.fetch.git;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * The rule the git floor holds under (ADR-0065 D10, note of 2026-12-13), from the other side: no production class of
 * the service starts a process but {@link GitCommand}, which allows only {@link GitCommand#SUBCOMMANDS}, and
 * {@link GitVersionCheck}, which asks {@code --version} only. A new process start anywhere else fails this test, so the
 * subcommand allowlist cannot be bypassed without a reviewer seeing it.
 */
class GitProcessStartTest {

    /** The service's modules, from this module's directory, where Gradle runs the tests. */
    private static final Path SERVICE = Path.of("..").toAbsolutePath().normalize();

    @Test
    void onlyTheGitCommandAndTheVersionCheckStartAProcess() throws IOException {
        List<String> starters;
        try (Stream<Path> files = Files.walk(SERVICE)) {
            starters = files.filter(file -> file.toString().endsWith(".java"))
                    .filter(file -> file.toString().contains("/src/main/java/"))
                    .filter(file -> !file.toString().contains("/build/"))
                    .filter(GitProcessStartTest::startsAProcess)
                    .map(file -> file.getFileName().toString())
                    .sorted()
                    .toList();
        }

        assertThat(starters).containsExactly("GitCommand.java", "GitVersionCheck.java");
    }

    @Test
    void theVersionCheckAsksOnlyForTheVersion() throws IOException {
        String source = Files.readString(
                SERVICE.resolve("packs/src/main/java/ai/speckitty/charter/packs/infra/fetch/git/GitVersionCheck.java"),
                StandardCharsets.UTF_8);

        assertThat(source).contains("new ProcessBuilder(List.of(binary.toString(), \"--version\"))");
        assertThat(source.split("new ProcessBuilder", -1)).hasSize(2);
    }

    private static boolean startsAProcess(Path file) {
        try {
            String source = Files.readString(file, StandardCharsets.UTF_8);
            return source.contains("new ProcessBuilder") || source.contains("Runtime.getRuntime().exec");
        } catch (IOException unreadable) {
            throw new IllegalStateException("cannot read " + file, unreadable);
        }
    }
}
