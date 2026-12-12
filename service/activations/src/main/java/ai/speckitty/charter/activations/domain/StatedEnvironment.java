package ai.speckitty.charter.activations.domain;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * The environment a read is answered in (I-1 spec §2, D2, D3): the facts the activation establishes, combined with the
 * facts the request states, each resolved against the closure's facets and classified. It is pure: it reads nothing,
 * and it never changes what is in force (D4).
 *
 * <p>A request fact is a {@link Classification#SUPPLEMENT} when nothing is established for its facet, a
 * {@link Classification#REFINEMENT} when its values are a subset of the established ones (equal, for a facet of
 * cardinality one), and a {@link Classification#CONTRADICTION} otherwise. A contradicted facet is undetermined for
 * evaluation: neither value is chosen. An established fact the closure no longer declares is
 * {@link Classification#UNRESOLVED} and treated as unstated; it never refuses a read.
 */
public final class StatedEnvironment {

    /** A facet the closure does not declare. */
    public static final String FACET_UNKNOWN = "environment_facet_unknown";

    /** A value the facet does not hold in the closure. */
    public static final String VALUE_UNKNOWN = "environment_value_unknown";

    /** A bare name several facets share, or a value two unrelated packs both add. */
    public static final String FACET_AMBIGUOUS = "environment_facet_ambiguous";

    /** More than one value for a facet of cardinality one. */
    public static final String VALUE_CARDINALITY = "environment_value_cardinality";

    /** A facet reserved for {@code applies_to_languages} (staging B, #712). */
    public static final String LANGUAGE_RESERVED = "applicability_language_reserved";

    /** Where a fact comes from. */
    public enum Origin {
        /** The activation establishes it. */
        ESTABLISHED("established"),
        /** The request states it. */
        REQUEST("request");

        private final String token;

        Origin(String token) {
            this.token = token;
        }

        /**
         * The wire token.
         *
         * @return the token
         */
        public String token() {
            return token;
        }
    }

    /** How a fact stands against the others for its facet. */
    public enum Classification {
        /** Established, and the request states nothing for its facet. */
        ESTABLISHED("established"),
        /** Stated by the request where nothing is established. */
        SUPPLEMENT("supplement"),
        /** Stated by the request within what is established. */
        REFINEMENT("refinement"),
        /** Stated by the request against what is established; the facet is undetermined. */
        CONTRADICTION("contradiction"),
        /** Established, but the closure no longer declares its facet or a value; treated as unstated. */
        UNRESOLVED("unresolved");

        private final String token;

        Classification(String token) {
            this.token = token;
        }

        /**
         * The wire token.
         *
         * @return the token
         */
        public String token() {
            return token;
        }
    }

    /**
     * One fact of the answer's {@code environment[]}.
     *
     * @param facet the facet, qualified; as written when unresolved
     * @param values the values, sorted by code point
     * @param origin where it comes from
     * @param classification how it stands
     */
    public record Fact(String facet, SortedSet<String> values, Origin origin, Classification classification) {
        /**
         * Checks the parts.
         *
         * @param facet the facet
         * @param values the values
         * @param origin the origin
         * @param classification the classification
         */
        public Fact {
            Objects.requireNonNull(facet, "facet");
            values = Collections.unmodifiableSortedSet(sorted(values));
            Objects.requireNonNull(origin, "origin");
            Objects.requireNonNull(classification, "classification");
        }
    }

    /**
     * A statement the closure cannot resolve.
     *
     * @param facet the facet as written
     * @param code its code
     * @param detail a sentence for the reader
     */
    public record Fault(String facet, String code, String detail) {}

    /**
     * Statements resolved against the closure's facets.
     *
     * @param facts the resolved facts, by qualified facet
     * @param faults what could not be resolved, in the statements' order
     */
    public record Resolved(SortedMap<String, SortedSet<String>> facts, List<Fault> faults) {
        /**
         * Copies the parts.
         *
         * @param facts the facts
         * @param faults the faults
         */
        public Resolved {
            facts = Collections.unmodifiableSortedMap(new TreeMap<>(facts));
            faults = List.copyOf(faults);
        }
    }

    private final List<Fact> facts;
    private final SortedMap<String, SortedSet<String>> evaluated;
    private final SortedSet<String> contradicted;

    private StatedEnvironment(
            List<Fact> facts, SortedMap<String, SortedSet<String>> evaluated, SortedSet<String> contradicted) {
        this.facts = List.copyOf(facts);
        this.evaluated = Collections.unmodifiableSortedMap(evaluated);
        this.contradicted = Collections.unmodifiableSortedSet(contradicted);
    }

    /** The environment of a read that states nothing, in an activation that establishes nothing. */
    public static final StatedEnvironment NONE = new StatedEnvironment(List.of(), new TreeMap<>(), new TreeSet<>());

    /**
     * Resolves statements against the closure's facets: a facet written twice, or by two names of one facet, keeps the
     * union of its values. Each statement the closure cannot resolve is one fault, and is left out.
     *
     * @param written the statements, by facet as written
     * @param index the closure's facets
     * @return the facts and the faults
     */
    public static Resolved resolve(Map<String, ? extends Collection<String>> written, FacetIndex index) {
        SortedMap<String, SortedSet<String>> facts = new TreeMap<>(ActivationDocument.CODE_POINT_ORDER);
        List<Fault> faults = new ArrayList<>();
        Map<String, FacetIndex.Facet> facets = new LinkedHashMap<>();
        written.forEach((name, values) -> {
            switch (index.resolve(name)) {
                case FacetIndex.Resolution.Found found -> {
                    FacetIndex.Facet facet = found.facet();
                    if (facet.reservedForLanguages()) {
                        faults.add(new Fault(
                                name,
                                LANGUAGE_RESERVED,
                                "The facet '" + facet.qualified() + "' is reserved for languages while"
                                        + " applies_to_languages carries language (#712); state languages instead."));
                        return;
                    }
                    List<String> unknown = values.stream()
                            .filter(value -> !facet.values().contains(value))
                            .toList();
                    List<String> conflicted =
                            values.stream().filter(facet.conflicted()::contains).toList();
                    if (!unknown.isEmpty()) {
                        faults.add(new Fault(
                                name,
                                VALUE_UNKNOWN,
                                "The facet '" + facet.qualified() + "' has no value " + quoted(unknown) + "; its values"
                                        + " are " + quoted(facet.values()) + "."));
                    } else if (!conflicted.isEmpty()) {
                        faults.add(new Fault(
                                name,
                                FACET_AMBIGUOUS,
                                "Two packs of the closure, neither depending on the other, add the value "
                                        + quoted(conflicted) + " to the facet '" + facet.qualified() + "'."));
                    } else {
                        facts.computeIfAbsent(
                                        facet.qualified(), f -> new TreeSet<>(ActivationDocument.CODE_POINT_ORDER))
                                .addAll(values);
                        facets.put(facet.qualified(), facet);
                    }
                }
                case FacetIndex.Resolution.Ambiguous ambiguous ->
                    faults.add(new Fault(
                            name,
                            FACET_AMBIGUOUS,
                            "The facet name '" + name + "' names " + quoted(ambiguous.candidates())
                                    + "; write it <pack>::<id>."));
                case FacetIndex.Resolution.Unknown unknown ->
                    faults.add(new Fault(
                            name, FACET_UNKNOWN, "No pack of the closure declares the facet '" + name + "'."));
            }
        });
        facts.forEach((qualified, values) -> {
            if (values.size() > 1 && takesOne(facets, qualified)) {
                faults.add(new Fault(
                        qualified,
                        VALUE_CARDINALITY,
                        "The facet '" + qualified + "' takes one value, not " + quoted(List.copyOf(values)) + "."));
            }
        });
        facts.keySet().removeIf(qualified -> values(facts, qualified).size() > 1 && takesOne(facets, qualified));
        return new Resolved(facts, faults);
    }

    /**
     * The environment of a read: the established facts, re-resolved against the closure as it is now, and the
     * request's, classified against them.
     *
     * @param established the activation's stored facts, by qualified facet
     * @param request the request's resolved facts, by qualified facet
     * @param index the closure's facets
     * @return the environment
     */
    public static StatedEnvironment of(
            Map<String, ? extends Collection<String>> established,
            Map<String, ? extends Collection<String>> request,
            FacetIndex index) {
        List<Fact> facts = new ArrayList<>();
        SortedMap<String, SortedSet<String>> evaluated = new TreeMap<>(ActivationDocument.CODE_POINT_ORDER);
        SortedSet<String> contradicted = new TreeSet<>(ActivationDocument.CODE_POINT_ORDER);
        SortedMap<String, SortedSet<String>> kept = new TreeMap<>(ActivationDocument.CODE_POINT_ORDER);
        new TreeMap<>(established).forEach((facet, values) -> {
            Resolved resolved = resolve(Map.of(facet, values), index);
            if (resolved.faults().isEmpty() && resolved.facts().containsKey(facet)) {
                kept.put(facet, sorted(values));
            } else {
                facts.add(new Fact(facet, sorted(values), Origin.ESTABLISHED, Classification.UNRESOLVED));
            }
        });
        kept.forEach((facet, values) -> {
            if (!request.containsKey(facet)) {
                facts.add(new Fact(facet, values, Origin.ESTABLISHED, Classification.ESTABLISHED));
                evaluated.put(facet, values);
            }
        });
        new TreeMap<>(request).forEach((facet, written) -> {
            SortedSet<String> values = sorted(written);
            SortedSet<String> base = kept.get(facet);
            Classification classification;
            if (base == null) {
                classification = Classification.SUPPLEMENT;
            } else if (base.containsAll(values)) {
                classification = Classification.REFINEMENT;
            } else {
                classification = Classification.CONTRADICTION;
            }
            if (base != null) {
                facts.add(new Fact(
                        facet,
                        base,
                        Origin.ESTABLISHED,
                        classification == Classification.CONTRADICTION
                                ? Classification.CONTRADICTION
                                : Classification.ESTABLISHED));
            }
            facts.add(new Fact(facet, values, Origin.REQUEST, classification));
            if (classification == Classification.CONTRADICTION) {
                contradicted.add(facet);
            } else {
                evaluated.put(facet, values);
            }
        });
        facts.sort(java.util.Comparator.comparing(Fact::facet, ActivationDocument.CODE_POINT_ORDER)
                .thenComparing(Fact::origin));
        return new StatedEnvironment(facts, evaluated, contradicted);
    }

    /**
     * Every fact of the read, for the answer's {@code environment[]}: by facet, the established one first.
     *
     * @return the facts
     */
    public List<Fact> facts() {
        return facts;
    }

    /**
     * The values evaluation reads for a facet: none when it is unstated, contradicted or unresolved.
     *
     * @param facet the qualified facet
     * @return the values, or empty
     */
    public SortedSet<String> stated(String facet) {
        return evaluated.getOrDefault(facet, Collections.emptySortedSet());
    }

    /**
     * Where the evaluated values of a facet come from.
     *
     * @param facet the qualified facet
     * @return the origin, request when the request states it
     */
    public Origin originOf(String facet) {
        return facts.stream().anyMatch(fact -> fact.facet().equals(facet) && fact.origin() == Origin.REQUEST)
                ? Origin.REQUEST
                : Origin.ESTABLISHED;
    }

    /**
     * Whether the request contradicts what is established for a facet.
     *
     * @param facet the qualified facet
     * @return {@code true} when contradicted
     */
    public boolean contradicted(String facet) {
        return contradicted.contains(facet);
    }

    private static boolean takesOne(Map<String, FacetIndex.Facet> facets, String qualified) {
        FacetIndex.Facet facet = facets.get(qualified);
        return facet != null && !facet.many();
    }

    private static SortedSet<String> values(Map<String, SortedSet<String>> facts, String facet) {
        return facts.getOrDefault(facet, Collections.emptySortedSet());
    }

    private static SortedSet<String> sorted(Collection<String> values) {
        TreeSet<String> out = new TreeSet<>(ActivationDocument.CODE_POINT_ORDER);
        out.addAll(values);
        return out;
    }

    private static String quoted(List<String> values) {
        return values.stream()
                .map(value -> "'" + value + "'")
                .reduce((a, b) -> a + ", " + b)
                .orElse("none");
    }
}
