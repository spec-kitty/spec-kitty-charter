package ai.speckitty.charter.activations.domain;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;

/**
 * Whether an in-force item applies in the environment of a read (I-1 spec §3, D1, D3, D4): a pure marking of the item,
 * never a change of what is in force. Every condition is evaluated, in facet order, and the outcome is the strong
 * Kleene conjunction: inapplicable when a condition fails, else undetermined when one is open, else applicable. An
 * item without conditions carries no mark and is applicable.
 *
 * <p>An item in force that an overrider with conditions names (a conditional specialisation, I-1 spec §3.2, L22) is
 * judged with its overriders by {@link EnvironmentMarking}: an applicable overrider replaces it ({@code replacedBy}),
 * an undetermined one leaves it undetermined ({@code replacementUndetermined}) unless its own conditions make it
 * inapplicable. {@code failed} and {@code open} always describe the item's own conditions.
 *
 * @param outcome the outcome
 * @param failed the item's own conditions the stated environment fails, by facet
 * @param open the item's own conditions nothing determines, by facet
 * @param replacedBy the overrider with conditions that applies, and so replaces the item here; the outcome is then
 *     inapplicable
 * @param replacementUndetermined the overrider with conditions that may replace the item, with its open conditions;
 *     the outcome is then undetermined
 */
public record Applicability(
        Outcome outcome,
        List<Failed> failed,
        List<Open> open,
        Optional<ArtifactRef> replacedBy,
        Optional<PendingReplacement> replacementUndetermined) {

    /** The mark of an item that pertains everywhere: it carries none on the wire. */
    public static final Applicability UNCONDITIONED = new Applicability(Outcome.APPLICABLE, List.of(), List.of());

    /**
     * Copies the lists, and checks that a replacement agrees with the outcome.
     *
     * @param outcome the outcome
     * @param failed the failed conditions
     * @param open the open conditions
     * @param replacedBy the overrider that replaces the item
     * @param replacementUndetermined the overrider that may replace it
     * @throws IllegalArgumentException when a replacement disagrees with the outcome, or both are given
     */
    public Applicability {
        Objects.requireNonNull(outcome, "outcome");
        failed = List.copyOf(failed);
        open = List.copyOf(open);
        Objects.requireNonNull(replacedBy, "replacedBy");
        Objects.requireNonNull(replacementUndetermined, "replacementUndetermined");
        if (replacedBy.isPresent() && outcome != Outcome.INAPPLICABLE) {
            throw new IllegalArgumentException("an item an overrider replaces is inapplicable");
        }
        if (replacementUndetermined.isPresent() && outcome != Outcome.UNDETERMINED) {
            throw new IllegalArgumentException("an item whose replacement is undetermined is undetermined");
        }
    }

    /**
     * The mark of an item's own conditions, with no overrider in it.
     *
     * @param outcome the outcome
     * @param failed the failed conditions
     * @param open the open conditions
     */
    public Applicability(Outcome outcome, List<Failed> failed, List<Open> open) {
        this(outcome, failed, open, Optional.empty(), Optional.empty());
    }

    /**
     * An overrider with conditions that may replace an item, and why it is undetermined.
     *
     * @param overrider the overrider
     * @param open the overrider's own open conditions, by facet
     */
    public record PendingReplacement(ArtifactRef overrider, List<Open> open) {

        /**
         * Copies the list.
         *
         * @param overrider the overrider
         * @param open its open conditions
         */
        public PendingReplacement {
            Objects.requireNonNull(overrider, "overrider");
            open = List.copyOf(open);
        }
    }

    /**
     * This mark, replaced by an overrider that applies: inapplicable, its own conditions kept as they are.
     *
     * @param overrider the overrider that applies
     * @return the mark
     */
    public Applicability replacedBy(ArtifactRef overrider) {
        return new Applicability(Outcome.INAPPLICABLE, failed, open, Optional.of(overrider), Optional.empty());
    }

    /**
     * This mark, with an overrider that is undetermined: undetermined, its own conditions kept as they are. Only for a
     * mark that is not inapplicable.
     *
     * @param overrider the overrider
     * @param overriderOpen the overrider's own open conditions
     * @return the mark
     */
    public Applicability replacementUndetermined(ArtifactRef overrider, List<Open> overriderOpen) {
        return new Applicability(
                Outcome.UNDETERMINED,
                failed,
                open,
                Optional.empty(),
                Optional.of(new PendingReplacement(overrider, overriderOpen)));
    }

    /** The outcome of an item's conditions. */
    public enum Outcome {
        /** Every condition holds. */
        APPLICABLE("applicable"),
        /** A condition fails. */
        INAPPLICABLE("inapplicable"),
        /** No condition fails, and one is open. */
        UNDETERMINED("undetermined");

        private final String token;

        Outcome(String token) {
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

    /** Whether a condition holds when the stated values meet its values, or when they do not. */
    public enum Mode {
        /** Holds when the stated values meet the condition's. */
        ANY_OF("any_of"),
        /** Holds when they do not. */
        NONE_OF("none_of");

        private final String token;

        Mode(String token) {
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

    /** Why an open condition is open. */
    public enum Reason {
        /** Nothing states the facet. */
        UNSTATED("unstated"),
        /** The request contradicts what the activation establishes. */
        CONTRADICTED("contradicted");

        private final String token;

        Reason(String token) {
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
     * One condition of an item, its facet resolved in the holding pack.
     *
     * @param facet the qualified facet
     * @param mode the mode
     * @param values the values it names
     */
    public record Condition(String facet, Mode mode, List<String> values) {
        /**
         * Copies the values.
         *
         * @param facet the facet
         * @param mode the mode
         * @param values the values
         */
        public Condition {
            Objects.requireNonNull(facet, "facet");
            Objects.requireNonNull(mode, "mode");
            values = List.copyOf(values);
        }

        /**
         * Whether the condition holds for a stated set.
         *
         * @param stated the stated values, not empty
         * @return {@code true} when it holds
         */
        boolean holdsFor(Set<String> stated) {
            boolean meets = values.stream().anyMatch(stated::contains);
            return mode == Mode.ANY_OF ? meets : !meets;
        }
    }

    /**
     * A condition the stated environment fails.
     *
     * @param facet the qualified facet
     * @param expected the condition
     * @param stated the values stated
     * @param origin where they come from
     */
    public record Failed(String facet, Condition expected, SortedSet<String> stated, StatedEnvironment.Origin origin) {}

    /**
     * A condition nothing determines.
     *
     * @param facet the qualified facet
     * @param reason why
     * @param values the facet's declared values, so an actor can state one or refer
     */
    public record Open(String facet, Reason reason, List<String> values) {}

    /**
     * Evaluates an item's conditions in an environment.
     *
     * @param conditions the item's conditions, resolved; empty for an unconditioned item
     * @param environment the read's environment
     * @param index the closure's facets, for the values an open condition lists
     * @return the mark
     */
    public static Applicability evaluate(List<Condition> conditions, StatedEnvironment environment, FacetIndex index) {
        if (conditions.isEmpty()) {
            return UNCONDITIONED;
        }
        List<Condition> ordered = new ArrayList<>(conditions);
        ordered.sort(Comparator.comparing(Condition::facet, ActivationDocument.CODE_POINT_ORDER));
        List<Failed> failed = new ArrayList<>();
        List<Open> open = new ArrayList<>();
        for (Condition condition : ordered) {
            SortedSet<String> stated = environment.stated(condition.facet());
            if (environment.contradicted(condition.facet())) {
                open.add(new Open(condition.facet(), Reason.CONTRADICTED, declared(index, condition.facet())));
            } else if (stated.isEmpty()) {
                open.add(new Open(condition.facet(), Reason.UNSTATED, declared(index, condition.facet())));
            } else if (!condition.holdsFor(stated)) {
                failed.add(new Failed(
                        condition.facet(), condition, new TreeSet<>(stated), environment.originOf(condition.facet())));
            }
        }
        Outcome outcome =
                !failed.isEmpty() ? Outcome.INAPPLICABLE : open.isEmpty() ? Outcome.APPLICABLE : Outcome.UNDETERMINED;
        return new Applicability(outcome, failed, open);
    }

    private static List<String> declared(FacetIndex index, String facet) {
        return index.facet(facet).map(FacetIndex.Facet::values).orElse(List.of());
    }
}
