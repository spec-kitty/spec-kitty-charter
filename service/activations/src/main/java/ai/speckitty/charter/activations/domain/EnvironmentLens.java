package ai.speckitty.charter.activations.domain;

import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.domain.RefusalViolation;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.stream.Collectors;

/**
 * What a read asks beyond its own query (I-1 spec §2, §3, §8.7, §8.10; J5): the facts the request states ({@code env})
 * and what it asks the items to carry beyond their default body (the repeatable include of its query: {@link Include}). It
 * changes the marking and the body of the answer, never what is in force (D4), so a list cursor does not bind it, and
 * the tag of the answer digests it.
 *
 * @param written the request's statements, by facet as written, each facet's values united across repeated entries
 * @param includes what the read serves on its items beyond their default body; empty when it asks nothing more
 */
public record EnvironmentLens(Map<String, List<String>> written, Set<Include> includes) {

    /** A read that states nothing and asks for nothing more. */
    public static final EnvironmentLens NONE = new EnvironmentLens(Map.of(), Set.of());

    /**
     * Copies the statements and the includes, the includes in the contract's order.
     *
     * @param written the statements
     * @param includes what is asked beyond the default body
     */
    public EnvironmentLens {
        Map<String, List<String>> copy = new LinkedHashMap<>();
        written.forEach((facet, values) -> copy.put(facet, List.copyOf(values)));
        written = Collections.unmodifiableMap(copy);
        includes = ordered(includes);
    }

    /**
     * Whether the read asks for one more thing on its items.
     *
     * @param include what may be asked
     * @return whether it is asked
     */
    public boolean asks(Include include) {
        return includes.contains(include);
    }

    /**
     * The lens of a request's {@code env} entries, each {@code <facet>:<value>[,<value>]} with the facet {@code <id>}
     * or {@code <pack>::<id>}: split at the last single {@code :}. The contract's pattern has refused a malformed entry
     * before this runs. A facet repeated across entries keeps the union of its values.
     *
     * @param env the entries, verbatim
     * @param includes the values of the query's include
     * @return the lens
     * @throws IllegalArgumentException when an entry has no {@code :} that separates a facet from its values
     */
    public static EnvironmentLens of(List<String> env, Set<Include> includes) {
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
        return new EnvironmentLens(written, includes);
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
     * Adds the read's {@code env} entries and every {@code include} value it asks, in the contract's order, to a
     * link's query parameters.
     *
     * @param parameter what adds one query parameter, by name and value
     */
    public void writeTo(java.util.function.BiConsumer<String, String> parameter) {
        entries().forEach(entry -> parameter.accept("env", entry));
        includes.forEach(include -> parameter.accept("include", include.token()));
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
     * The lens as one line of a tag's preimage: the resolved facts, sorted, and every include asked, in the contract's
     * order ({@code -} for none), so two reads that differ in what they include never share a tag.
     *
     * @param resolved the request's resolved facts
     * @param includes what is asked beyond the default body
     * @return the line
     */
    public static String normalized(Map<String, SortedSet<String>> resolved, Set<Include> includes) {
        Objects.requireNonNull(resolved, "resolved");
        String env = resolved.entrySet().stream()
                .map(fact -> fact.getKey() + "=" + String.join(",", fact.getValue()))
                .collect(Collectors.joining(";"));
        String include = ordered(includes).stream().map(Include::token).collect(Collectors.joining(","));
        return "env=" + (env.isEmpty() ? "-" : env) + "\ninclude=" + (include.isEmpty() ? "-" : include);
    }

    /** The includes in the contract's order, unmodifiable. */
    private static Set<Include> ordered(Set<Include> includes) {
        return includes.isEmpty()
                ? Set.of()
                : Collections.unmodifiableSet(EnumSet.copyOf(Objects.requireNonNull(includes, "includes")));
    }
}
