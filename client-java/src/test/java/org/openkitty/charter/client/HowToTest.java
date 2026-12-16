package org.openkitty.charter.client;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * The "generate your own client" how-to names the generator version this build uses, so a reader generates with the
 * same one. A bump of the catalog's openapi-generator version fails here until the page follows it. Its Python
 * command passes the options the build's {@code generatePythonClient} uses, the client the service job checks against
 * the built jar, so the recipe the page gives is the one CI proves.
 */
class HowToTest {

    private static final Pattern NAMED_VERSION =
            Pattern.compile("openapi-generator(?:-cli)?[ /-]+(\\d+\\.\\d+\\.\\d+)");

    private static final Pattern ADDITIONAL_PROPERTIES = Pattern.compile("--additional-properties=(\\S+)");

    @Test
    void everyGeneratorVersionTheHowToNamesIsTheBuildsPin() throws IOException {
        String pinned = System.getProperty("charter.client.generator-version");
        String page = Files.readString(Path.of(System.getProperty("charter.client.how-to")), StandardCharsets.UTF_8);

        Matcher named = NAMED_VERSION.matcher(page);
        int count = 0;
        while (named.find()) {
            assertThat(named.group(1))
                    .as("generator version at offset %d", named.start())
                    .isEqualTo(pinned);
            count++;
        }
        assertThat(count).as("generator versions named on the page").isGreaterThanOrEqualTo(3);
    }

    @Test
    void thePythonCommandMatchesTheBuild() throws IOException {
        String command = pythonCommand(page());
        Matcher options = ADDITIONAL_PROPERTIES.matcher(command);
        assertThat(options.find())
                .as("--additional-properties in the Python command")
                .isTrue();
        assertThat(options.group(1)).isEqualTo(System.getProperty("charter.client.python-options"));
        assertThat(command)
                .as("--openapi-normalizer in the Python command")
                .contains("--openapi-normalizer " + System.getProperty("charter.client.normalizer") + " ");
        assertThat(command).contains(" -t templates ");
        assertThat(command).contains("--package-name " + System.getProperty("charter.client.python-package") + " ");
    }

    @Test
    void theJavaCommandAppliesTheBuildsNormalizerRule() throws IOException {
        assertThat(command(page(), "generate -g java"))
                .as("--openapi-normalizer in the Java command")
                .contains("--openapi-normalizer " + System.getProperty("charter.client.normalizer") + " ");
    }

    @Test
    void theGuidesEnumPatchAddsTheLinesTheBuildAdds() throws IOException {
        String script = enumPatchScript(page());
        String patch = System.getProperty("charter.client.python-enum-patch");
        int anchorEnd = patch.indexOf('\n') + 1;
        List<String> lines = script.lines().map(String::strip).toList();

        // The script's anchor assignment is the build's anchor line.
        String anchorLine = lines.stream()
                .filter(line -> line.startsWith("anchor = "))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no `anchor = ` in the guide's enum-template script"));
        assertThat(unquote(anchorLine.substring("anchor = ".length()))).isEqualTo(patch.substring(0, anchorEnd));

        // The lines of `missing = (...)`, each a Python string, are the build's method: contiguous and in order.
        int open = lines.indexOf("missing = (");
        assertThat(open).as("`missing = (` in the guide's script").isNotNegative();
        StringBuilder missing = new StringBuilder();
        for (int i = open + 1; !lines.get(i).equals(")"); i++) {
            missing.append(unquote(lines.get(i)));
        }
        assertThat(missing.toString()).isEqualTo(patch.substring(anchorEnd));
    }

    private static String page() throws IOException {
        return Files.readString(Path.of(System.getProperty("charter.client.how-to")), StandardCharsets.UTF_8);
    }

    /** Step 4's `python3 - <<'EOF'` script: the text between the heredoc's opening and its closing EOF line. */
    private static String enumPatchScript(String page) {
        String opening = "python3 - <<'EOF'\n";
        int start = page.indexOf(opening);
        assertThat(start).as("the enum-template script's heredoc on the page").isNotNegative();
        start += opening.length();
        int end = page.indexOf("\nEOF\n", start);
        assertThat(end).as("the heredoc's closing EOF").isNotNegative();
        return page.substring(start, end);
    }

    /** The value of one Python string literal on a line, with the quotes dropped and {@code \n} read as a newline. */
    private static String unquote(String literal) {
        char quote = literal.charAt(0);
        assertThat(quote).as("a quoted Python string: " + literal).isIn('"', '\'');
        return literal.substring(1, literal.lastIndexOf(quote)).replace("\\n", "\n");
    }

    /** The `generate -g python` command of the page, its continuation lines (ending in a backslash) joined. */
    private static String pythonCommand(String page) {
        return command(page, "generate -g python");
    }

    /** The command that starts with {@code start} on the page, its continued lines joined. */
    private static String command(String page, String start) {
        int from = page.indexOf(start);
        assertThat(from).as("a `%s` command on the page", start).isNotNegative();
        StringBuilder command = new StringBuilder();
        for (String line : page.substring(from).split("\n", -1)) {
            boolean continued = line.endsWith("\\");
            command.append(continued ? line.substring(0, line.length() - 1) : line)
                    .append(' ');
            if (!continued) {
                break;
            }
        }
        return command.toString();
    }
}
