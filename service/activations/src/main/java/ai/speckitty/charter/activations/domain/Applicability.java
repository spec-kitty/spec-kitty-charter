package ai.speckitty.charter.activations.domain;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;

/**
 * Whether an in-force item applies in the environment of a read (I-1 spec §3, D1, D3, D4): a pure marking of the item,
 * never a change of what is in force. Every condition is evaluated, in facet order, and the outcome is the strong
 * Kleene conjunction: inapplicable when a condition fails, else undetermined when one is open, else applicable. An
 * item without conditions carries no mark and is applicable.
 *
 * @param outcome the outcome
 * @param failed the conditions the stated environment fails, by facet
 * @param open the conditions nothing determines, by facet
 */
public record Applicability(Outcome outcome, List<Failed> failed, List<Open> open) {

    /** The mark of an item that pertains everywhere: it carries none on the wire. */
    public static final Applicability UNCONDITIONED = new Applicability(Outcome.APPLICABLE, List.of(), List.of());

    /**
     * Copies the lists.
     *
     * @param outcome the outcome
     * @param failed the failed conditions
     * @param open the open conditions
     */
    public Applicability {
        Objects.requireNonNull(outcome, "outcome");
        failed = List.copyOf(failed);
        open = List.copyOf(open);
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
