package ai.speckitty.charter.activations.domain;

import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.domain.RefusalViolation;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.stream.Collectors;

/**
 * What a read asks beyond its own query (I-1 spec §2, §3, §8.7, §8.10): the facts the request states ({@code env}) and
 * whether it asks for considerations ({@code include=considerations}). It changes the marking and the body of the
 * answer, never what is in force (D4), so a list cursor does not bind it, and the tag of the answer digests it.
 *
 * @param written the request's statements, by facet as written, each facet's values united across repeated entries
 * @param considerations whether the read serves considerations and allowances on its items
 */
public record EnvironmentLens(Map<String, List<String>> written, boolean considerations) {

    /** A read that states nothing and asks for nothing more. */
    public static final EnvironmentLens NONE = new EnvironmentLens(Map.of(), false);

    /**
     * Copies the statements.
     *
     * @param written the statements
     * @param considerations whether considerations are asked
     */
    public EnvironmentLens {
        Map<String, List<String>> copy = new LinkedHashMap<>();
        written.forEach((facet, values) -> copy.put(facet, List.copyOf(values)));
        written = Collections.unmodifiableMap(copy);
    }

    /**
     * The lens of a request's {@code env} entries, each {@code <facet>:<value>[,<value>]} with the facet {@code <id>}
     * or {@code <pack>::<id>}: split at the last single {@code :}. The contract's pattern has refused a malformed entry
     * before this runs. A facet repeated across entries keeps the union of its values.
     *
     * @param env the entries, verbatim
     * @param considerations whether {@code include=considerations} is asked
     * @return the lens
     * @throws IllegalArgumentException when an entry has no {@code :} that separates a facet from its values
     */
    public static EnvironmentLens of(List<String> env, boolean considerations) {
        Map<String, List<String>> written = new LinkedHashMap<>();
        for (String entry : env) {
            int at = lastSingleColon(entry);
            if (at <= 0 || at == entry.length() - 1) {
                throw new IllegalArgumentException("An env entry is <facet>:<value>[,<value>], not '" + entry + "'.");
            }
            List<String> values = written.computeIfAbsent(entry.substring(0, at), facet -> new ArrayList<>());
            for (String value : entry.substring(at + 1).split(",", -1)) {
                if (!values.contains(value)) {
                    values.add(value);
                }
            }
        }
        return new EnvironmentLens(written, considerations);
    }

    /**
     * The statements as {@code env} entries, one per facet as written with its values joined by {@code ,}: what a link
     * that repeats the read writes. Entries that repeated a facet come back as the one entry their union is.
     *
     * @return the entries, in the order their facets were first written
     */
    public List<String> entries() {
        return written.entrySet().stream()
                .map(entry -> entry.getKey() + ":" + String.join(",", entry.getValue()))
                .toList();
    }

    /**
     * Adds the read's {@code env} entries and its {@code include}, when asked, to a link's query parameters.
     *
     * @param parameter what adds one query parameter, by name and value
     */
    public void writeTo(java.util.function.BiConsumer<String, String> parameter) {
        entries().forEach(entry -> parameter.accept("env", entry));
        if (considerations) {
            parameter.accept("include", "considerations");
        }
    }

    private static int lastSingleColon(String entry) {
        for (int i = entry.length() - 1; i >= 0; i--) {
            if (entry.charAt(i) == ':'
                    && (i == 0 || entry.charAt(i - 1) != ':')
                    && (i == entry.length() - 1 || entry.charAt(i + 1) != ':')) {
                return i;
            }
        }
        return -1;
    }

    /**
     * The request's facts, resolved against the closure's facets.
     *
     * @param index the closure's facets
     * @return the facts, by qualified facet
     * @throws CharterRefusal {@code 422 validation_failed} naming each statement the closure cannot resolve, with its
     *     {@code environment_*} code
     */
    public SortedMap<String, SortedSet<String>> resolve(FacetIndex index) {
        StatedEnvironment.Resolved resolved = StatedEnvironment.resolve(written, index);
        if (!resolved.faults().isEmpty()) {
            List<RefusalViolation> violations = resolved.faults().stream()
                    .map(fault ->
                            new RefusalViolation("", fault.code(), "env " + fault.facet() + ": " + fault.detail()))
                    .toList();
            throw CharterRefusal.withViolations(
                    RefusalCode.VALIDATION_FAILED,
                    violations.stream().map(RefusalViolation::detail).collect(Collectors.joining(" ")),
                    violations);
        }
        return resolved.facts();
    }

    /**
     * The lens as one line of a tag's preimage: the resolved facts, sorted, and the include.
     *
     * @param resolved the request's resolved facts
     * @param considerations whether considerations are asked
     * @return the line
     */
    public static String normalized(Map<String, SortedSet<String>> resolved, boolean considerations) {
        Objects.requireNonNull(resolved, "resolved");
        String env = resolved.entrySet().stream()
                .map(fact -> fact.getKey() + "=" + String.join(",", fact.getValue()))
                .collect(Collectors.joining(";"));
        return "env=" + (env.isEmpty() ? "-" : env) + "\ninclude=" + (considerations ? "considerations" : "-");
    }
}
