package ai.speckitty.charter.activations.domain;

import ai.speckitty.charter.activations.domain.MergedSnapshot.ArtifactState;
import ai.speckitty.charter.activations.domain.MergedSnapshot.InForceAnswer;
import ai.speckitty.charter.activations.domain.MergedSnapshot.InForceQuery;
import ai.speckitty.charter.kernel.domain.ArtifactKind;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

/**
 * The compose guarantee (B2-3, ADR-0087 amendment of 2026-12-13, as approved by the Architect): a write that holds only
 * modification authority ({@code activation:modify}) may add to what an activation has established, and may not undo
 * or undermine it. The choices an activation has established are judged on the document the write starts from (the
 * stored one less its stale ids and unheld pins, rule W11):
 *
 * <ul>
 *   <li>every selection it holds and every exclusion (deny entry) it holds;
 *   <li>every artifact its in-force resolution puts in force (selected, required or locked).
 * </ul>
 *
 * <p>A write undermines one when, judged by its effect and not by its operation's name, it removes a selection or adds
 * an exclusion ({@link Effect#REMOVED}), clears an exclusion ({@link Effect#EXCLUSION_CLEARED}), leaves an artifact in
 * force before it overridden after it ({@link Effect#OVERRIDDEN}) or out of force for any other reason
 * ({@link Effect#OUT_OF_FORCE}), puts an artifact in force in a tension that nothing in force reconciles with an
 * artifact in force before it ({@link Effect#CONFLICT}, whatever condition the tension states: a conflict under a
 * condition is still a conflict, and the refusal only routes the write to a composer), or puts an agent profile in
 * force that changes which profiles fill a role an established profile filled, in any environment a request may state
 * over the facets the profiles' conditions name ({@link Effect#ROLE_SUBSTITUTED}; a tie counts as a change). Each is the authority of
 * {@code activation:compose}. A write that only adds, leaving every established choice in force as it was, undermines
 * nothing.
 *
 * <p>The version of an artifact in force cannot change within a write: a write never changes {@code packs} other than
 * by dropping a pin no pack holds, the in-force resolution does not consult pins, and the write reads one snapshot of
 * the closure (rule W9). So another artifact takes an established choice's place only through an {@code overrides}
 * edge ({@link Effect#OVERRIDDEN}) or a role's selection ({@link Effect#ROLE_SUBSTITUTED}). An overrider that writes
 * conditions hides nothing (L22): its target stays in force, marked {@code conditionally_overridden}, so it undermines
 * nothing by that edge.
 */
public final class EstablishedChoices {

    private EstablishedChoices() {}

    /** How a write undermines an established choice. */
    public enum Effect {
        /** The write removes the selection, or adds an exclusion of the artifact. */
        REMOVED,
        /** The write clears the artifact's exclusion. */
        EXCLUSION_CLEARED,
        /** The artifact is in force before the write, and an artifact in force after it overrides it. */
        OVERRIDDEN,
        /** The artifact is in force before the write, and out of force after it for a reason other than an override. */
        OUT_OF_FORCE,
        /**
         * The artifact is in force before the write, and an artifact the write puts in force is in a tension with it
         * that nothing in force reconciles.
         */
        CONFLICT,
        /**
         * The agent profile filled a role before the write, by its role fit, and the write puts in force a profile that
         * changes which profiles fill that role (ADR-0069 decision 4's selection: tier, then depth, then priority).
         */
        ROLE_SUBSTITUTED
    }

    /**
     * One established choice a write undermines.
     *
     * @param choice the artifact the choice is about
     * @param effect how the write undermines it
     * @param by the artifacts in force after the write that override it, conflict with it or fill its role (every
     *     filler after the write, the choice itself included when it ties), sorted;
     *     empty for the other effects
     * @param role the role a {@link Effect#ROLE_SUBSTITUTED} profile filled; empty for the other effects
     */
    public record Undermining(ArtifactRef choice, Effect effect, List<ArtifactRef> by, Optional<String> role) {

        /**
         * Checks and copies the fields.
         *
         * @param choice the artifact
         * @param effect the effect
         * @param by the overriders, the conflicting artifacts or the new fillers of the role
         * @param role the role, for a substitution
         */
        public Undermining {
            Objects.requireNonNull(choice, "choice");
            Objects.requireNonNull(effect, "effect");
            by = List.copyOf(new TreeSet<>(Objects.requireNonNull(by, "by")));
            Objects.requireNonNull(role, "role");
        }

        /**
         * An undermining that names no role.
         *
         * @param choice the artifact
         * @param effect the effect
         * @param by the overriders or the conflicting artifacts
         */
        public Undermining(ArtifactRef choice, Effect effect, List<ArtifactRef> by) {
            this(choice, effect, by, Optional.empty());
        }

        /**
         * The undermining in words, for the detail of the refusal.
         *
         * @return a clause, such as {@code directive:T would be overridden by directive:E}
         */
        public String describe() {
            String urn = choice.urn();
            String others = by.stream().map(ArtifactRef::urn).collect(Collectors.joining(", "));
            return switch (effect) {
                case REMOVED -> urn + " would be removed";
                case EXCLUSION_CLEARED -> "the exclusion of " + urn + " would be cleared";
                case OVERRIDDEN -> urn + " would be overridden by " + others;
                case OUT_OF_FORCE -> urn + " would leave force";
                case CONFLICT -> urn + " would be in an unreconciled tension with " + others;
                case ROLE_SUBSTITUTED ->
                    "the role " + role.orElse("") + ", which " + urn + " fills, would be filled by " + others;
            };
        }
    }

    /** The tensions in force under a document's request, as a write's session answers them. */
    @FunctionalInterface
    public interface TensionFacts {

        /**
         * The tensions in force under a request.
         *
         * @param query what the document selects, denies and filters
         * @return the tensions, each with the artifacts in force that reconcile it
         * @throws ai.speckitty.charter.kernel.domain.CharterRefusal when the closure cannot be resolved
         */
        List<TensionSnapshot> tensions(InForceQuery query);
    }

    /**
     * One role, in one asked environment, whose fillers by role fit a write changes: the profiles the selection picks
     * before and after it. A tie is a change like any other: a profile that comes to share a role takes part of it
     * over.
     *
     * @param role the role
     * @param context the asked environment, such as {@code env alpha::language:java}; empty when the request states
     *     nothing beyond the activation's established facts
     * @param before the profiles that filled it before the write by role fit; never empty
     * @param after the profiles that fill it after the write by role fit
     */
    public record RoleChange(String role, String context, Set<String> before, Set<String> after) {

        /**
         * Checks and copies the fields.
         *
         * @param role the role
         * @param context the context
         * @param before the fillers before
         * @param after the fillers after
         */
        public RoleChange {
            Objects.requireNonNull(role, "role");
            Objects.requireNonNull(context, "context");
            before = Set.copyOf(new TreeSet<>(before));
            after = Set.copyOf(new TreeSet<>(after));
            if (before.isEmpty()) {
                throw new IllegalArgumentException(
                        "a role no profile filled before the write is no established choice");
            }
        }

        /**
         * The role as the refusal names it.
         *
         * @return the role, with the environment in parentheses when one is asked
         */
        public String label() {
            return context.isEmpty() ? role : role + " (" + context + ")";
        }
    }

    /** Which roles' fillers a write changes, as a write's session and the profiles slice's selection answer. */
    @FunctionalInterface
    public interface RoleFacts {

        /**
         * The roles, each in each asked environment, whose fillers by role fit differ between two documents, where some
         * profile filled the role before. A document is asked whole: its selections decide the candidates in force, and
         * its established facts the environment they are marked in (I-1 A2).
         *
         * @param before the document the write starts from
         * @param after the document the write computed
         * @return the changes
         * @throws ai.speckitty.charter.kernel.domain.CharterRefusal when the closure cannot be resolved
         */
        List<RoleChange> changes(ActivationDocument before, ActivationDocument after);
    }

    /**
     * The established choices a write undermines: empty when the write only adds.
     *
     * @param before the document the write started from: the stored one less its stale ids and unheld pins
     * @param change what the write computed from it
     * @param inForce the in-force resolution of the write's closure
     * @param tensions the tensions in force of the write's closure, asked only when the write puts an artifact in force
     * @param roles the role fillers of the write's closure, asked only when the write puts an agent profile in force
     * @return one entry per undermined choice, sorted by artifact; an artifact is entered once, with the first effect
     *     that holds in the order of {@link Effect}
     */
    public static List<Undermining> undermined(
            ActivationDocument before,
            ActivationChange change,
            InForceFacts inForce,
            TensionFacts tensions,
            RoleFacts roles) {
        Map<ArtifactRef, Undermining> found = new TreeMap<>();
        change.applied().stream()
                .filter(applied -> applied.change() == ActivationChange.Change.REMOVED)
                .forEach(applied ->
                        found.putIfAbsent(applied.ref(), new Undermining(applied.ref(), Effect.REMOVED, List.of())));
        change.cleared()
                .forEach(ref -> found.putIfAbsent(ref, new Undermining(ref, Effect.EXCLUSION_CLEARED, List.of())));
        InForceQuery afterQuery = EffectiveSet.queryOf(change.after());
        Set<ArtifactRef> established = active(inForce.inForce(EffectiveSet.queryOf(before)));
        InForceAnswer after = inForce.inForce(afterQuery);
        for (ArtifactRef ref : established) {
            ArtifactState state = after.states().get(ref);
            if (state == null || state.state() != EffectiveSet.State.ACTIVE) {
                found.putIfAbsent(ref, leftForce(ref, state));
            }
        }
        Set<ArtifactRef> arrived = active(after);
        arrived.removeAll(established);
        if (!arrived.isEmpty()) {
            conflicts(established, arrived, tensions.tensions(afterQuery)).forEach(found::putIfAbsent);
        }
        if (arrived.stream().anyMatch(ref -> ref.kind() == ArtifactKind.AGENT_PROFILE)) {
            substitutions(roles.changes(before, change.after())).forEach(found::putIfAbsent);
        }
        return List.copyOf(found.values());
    }

    /** Each profile that filled a role before the write whose fillers the write changes, with the new fillers. */
    private static Map<ArtifactRef, Undermining> substitutions(List<RoleChange> changes) {
        Map<ArtifactRef, Undermining> found = new TreeMap<>();
        for (RoleChange change : changes) {
            List<ArtifactRef> now =
                    change.after().stream().map(EstablishedChoices::profile).toList();
            new TreeSet<>(change.before())
                    .forEach(id -> found.putIfAbsent(
                            profile(id),
                            new Undermining(profile(id), Effect.ROLE_SUBSTITUTED, now, Optional.of(change.label()))));
        }
        return found;
    }

    private static ArtifactRef profile(String id) {
        return new ArtifactRef(ArtifactKind.AGENT_PROFILE, id);
    }

    /**
     * The detail of the refusal of an undermining write: the scope its effect needs, not the operation's, and each
     * choice it would undermine.
     *
     * @param undermined what {@link #undermined} found; not empty
     * @return the sentence
     */
    public static String reason(List<Undermining> undermined) {
        return "This write needs activation:compose, which the token does not hold: only activation:compose may undo or"
                + " undermine a choice the activation has established, and this write would: "
                + undermined.stream().map(Undermining::describe).collect(Collectors.joining("; ")) + ".";
    }

    private static Undermining leftForce(ArtifactRef ref, @Nullable ArtifactState state) {
        if (state != null && state.reason() == EffectiveSet.Reason.OVERRIDDEN) {
            return new Undermining(ref, Effect.OVERRIDDEN, state.overriddenBy());
        }
        return new Undermining(ref, Effect.OUT_OF_FORCE, List.of());
    }

    /** Each established artifact with the arrivals it is in an unreconciled tension with. */
    private static Map<ArtifactRef, Undermining> conflicts(
            Set<ArtifactRef> established, Set<ArtifactRef> arrived, List<TensionSnapshot> tensions) {
        Map<NodeRef, ArtifactRef> old = nodes(established);
        Map<NodeRef, ArtifactRef> fresh = nodes(arrived);
        Map<ArtifactRef, Set<ArtifactRef>> against = new TreeMap<>();
        for (TensionSnapshot tension : tensions) {
            if (tension.reconciledBy().isEmpty()) {
                pair(old.get(tension.source()), fresh.get(tension.target()), against);
                pair(old.get(tension.target()), fresh.get(tension.source()), against);
            }
        }
        Map<ArtifactRef, Undermining> found = new TreeMap<>();
        against.forEach((ref, others) -> found.put(ref, new Undermining(ref, Effect.CONFLICT, List.copyOf(others))));
        return found;
    }

    private static void pair(
            @Nullable ArtifactRef choice, @Nullable ArtifactRef arrival, Map<ArtifactRef, Set<ArtifactRef>> against) {
        if (choice != null && arrival != null) {
            against.computeIfAbsent(choice, _ -> new TreeSet<>()).add(arrival);
        }
    }

    private static Map<NodeRef, ArtifactRef> nodes(Set<ArtifactRef> refs) {
        Map<NodeRef, ArtifactRef> nodes = new TreeMap<>();
        refs.forEach(ref -> nodes.put(NodeRef.of(ref), ref));
        return nodes;
    }

    /** What an answer puts in force. */
    private static Set<ArtifactRef> active(InForceAnswer answer) {
        Set<ArtifactRef> active = new TreeSet<>();
        answer.states().values().stream()
                .filter(state -> state.state() == EffectiveSet.State.ACTIVE)
                .forEach(state -> active.add(state.ref()));
        return active;
    }
}
