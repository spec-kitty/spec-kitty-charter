package ai.speckitty.charter.activations.domain;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The facets an activation's closure declares (I-1, D5), as the activation domain reads them: each by its qualified
 * name, with its cardinality, its values and the values two unrelated packs of the closure both add. It resolves a
 * stated facet name, the one way a request or an established fact names a facet (I-1 spec §1.2): a qualified name
 * names that facet, and a bare name the one facet of that id, if exactly one exists.
 *
 * @param facets the facets, sorted by qualified name
 */
public record FacetIndex(List<Facet> facets) {

    /** The index of a closure that declares no facet. */
    public static final FacetIndex NONE = new FacetIndex(List.of());

    /** The separator of a qualified name. */
    public static final String SEPARATOR = "::";

    /**
     * Sorts and copies the facets.
     *
     * @param facets the facets
     */
    public FacetIndex {
        facets = facets.stream()
                .sorted(Comparator.comparing(Facet::qualified, ActivationDocument.CODE_POINT_ORDER))
                .toList();
    }

    /**
     * One facet of the closure.
     *
     * @param qualified its name, {@code <pack>::<id>}
     * @param many whether one environment can state several of its values
     * @param reservedForLanguages whether its declaration reserves it for {@code applies_to_languages} (#712)
     * @param values its values in the closure, in the catalogue's order
     * @param conflicted the values two unrelated packs of the closure both add ({@code facet_value_conflict}); a fact
     *     naming one is ambiguous
     */
    public record Facet(
            String qualified, boolean many, boolean reservedForLanguages, List<String> values, Set<String> conflicted) {

        /**
         * Checks and copies the parts.
         *
         * @param qualified the name
         * @param many the cardinality
         * @param reservedForLanguages the reservation
         * @param values the values
         * @param conflicted the conflicted values
         */
        public Facet {
            Objects.requireNonNull(qualified, "qualified");
            if (!qualified.contains(SEPARATOR)) {
                throw new IllegalArgumentException("A facet's name is qualified, not '" + qualified + "'.");
            }
            values = List.copyOf(values);
            conflicted = Set.copyOf(conflicted);
        }

        /**
         * The facet's id, its name without the pack.
         *
         * @return the id
         */
        public String id() {
            return qualified.substring(qualified.indexOf(SEPARATOR) + SEPARATOR.length());
        }
    }

    /** What a stated facet name resolves to. */
    public sealed interface Resolution {

        /**
         * The name names this facet.
         *
         * @param facet the facet
         */
        record Found(Facet facet) implements Resolution {}

        /**
         * A bare name several facets share ({@code environment_facet_ambiguous}).
         *
         * @param candidates their qualified names, sorted
         */
        record Ambiguous(List<String> candidates) implements Resolution {}

        /** No facet of the closure has the name ({@code environment_facet_unknown}). */
        record Unknown() implements Resolution {}
    }

    /**
     * Resolves a facet name as a request or an established fact states it.
     *
     * @param written {@code <id>} or {@code <pack>::<id>}
     * @return the resolution
     */
    public Resolution resolve(String written) {
        if (written.contains(SEPARATOR)) {
            return facet(written).<Resolution>map(Resolution.Found::new).orElseGet(Resolution.Unknown::new);
        }
        List<Facet> named =
                facets.stream().filter(facet -> facet.id().equals(written)).toList();
        if (named.size() == 1) {
            return new Resolution.Found(named.getFirst());
        }
        if (named.isEmpty()) {
            return new Resolution.Unknown();
        }
        return new Resolution.Ambiguous(named.stream().map(Facet::qualified).toList());
    }

    /**
     * The facet of a qualified name.
     *
     * @param qualified the name
     * @return the facet, when the closure declares it
     */
    public Optional<Facet> facet(String qualified) {
        return Optional.ofNullable(byName().get(qualified));
    }

    private Map<String, Facet> byName() {
        return facets.stream().collect(Collectors.toMap(Facet::qualified, Function.identity()));
    }
}
