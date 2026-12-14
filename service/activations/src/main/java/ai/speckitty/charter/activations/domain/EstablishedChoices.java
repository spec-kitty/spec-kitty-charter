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
 * force before it overridden after it ({@link Effect#OVERRIDDEN}), gives it an overrider with conditions it did not
 * have ({@link Effect#CONDITIONALLY_OVERRIDDEN}), leaves it out of force for any other reason
 * ({@link Effect#OUT_OF_FORCE}), puts an artifact in force in a tension that nothing in force reconciles with an
 * artifact in force before it ({@link Effect#CONFLICT}, whatever condition the tension states: a conflict under a
 * condition is still a conflict, and the refusal only routes the write to a composer), or puts an agent profile in
 * force that can take a role, primary or alt-role, that an agent profile in force before it can take, whatever either
 * one's conditions ({@link Effect#ROLE_CONTESTED}). Each is the authority of {@code activation:compose}. A write that only adds, leaving every established choice in force as it was, undermines
 * nothing.
 *
 * <p>The version of an artifact in force cannot change within a write: a write never changes {@code packs} other than
 * by dropping a pin no pack holds, the in-force resolution does not consult pins, and the write reads one snapshot of
 * the closure (rule W9). So another artifact takes an established choice's place only through an {@code overrides}
 * edge ({@link Effect#OVERRIDDEN}, {@link Effect#CONDITIONALLY_OVERRIDDEN}) or a role's selection
 * ({@link Effect#ROLE_CONTESTED}). An overrider that writes conditions keeps its target in force, marked
 * {@code conditionally_overridden} (L22), but every reader whose environment meets the conditions has the target
 * replaced: as a conflict under a condition is still a conflict, an override under a condition is still an override.
 *
 * <p>A role is judged by its structure, not by a selection: which profile a selection read picks depends on the
 * environment the reader states, and any new competitor for a role an established profile can take wins it in some
 * environment (by applicability, tier, depth, {@code routing-priority} or a tie). The same holds when the write changes
 * the in-force {@code specializes_from} ancestors of an established profile that shares a role with another established
 * one: its depth, which ranks before {@code routing-priority}, may change which of the two fills the role. So the rule is
 * sound for every reader's environment, costs one pass over the roles of the profiles in force, and is conservative: a
 * profile for a role no established profile can take, and an ancestor of a profile that shares no role with another
 * established one, stay allowed.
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
        /**
         * The artifact is in force before the write and stays in force after it, and an artifact in force after it that
         * did not before overrides it under conditions (L22): every reader whose environment meets them has it replaced.
         */
        CONDITIONALLY_OVERRIDDEN,
        /** The artifact is in force before the write, and out of force after it for a reason other than an override. */
        OUT_OF_FORCE,
        /**
         * The artifact is in force before the write, and an artifact the write puts in force is in a tension with it
         * that nothing in force reconciles.
         */
        CONFLICT,
        /**
         * The agent profile is in force before the write and can take a role, and the write puts in force another agent
         * profile that can take it too, or changes the in-force ancestors of an established one that can: a competitor
         * that some reader's environment would let fill the role.
         */
        ROLE_CONTESTED
    }

    /**
     * One established choice a write undermines.
     *
     * @param choice the artifact the choice is about
     * @param effect how the write undermines it
     * @param by the artifacts in force after the write that override it, conflict with it or compete for its role,
     *     sorted; empty for the other effects
     * @param role the role a {@link Effect#ROLE_CONTESTED} profile can take; empty for the other effects
     */
    public record Undermining(ArtifactRef choice, Effect effect, List<ArtifactRef> by, Optional<String> role) {

        /**
         * Checks and copies the fields.
         *
         * @param choice the artifact
         * @param effect the effect
         * @param by the overriders, the conflicting artifacts or the competitors for the role
         * @param role the role, for a contest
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
                case CONDITIONALLY_OVERRIDDEN ->
                    urn + " would be overridden by " + others + " wherever their conditions hold";
                case OUT_OF_FORCE -> urn + " would leave force";
                case CONFLICT -> urn + " would be in an unreconciled tension with " + others;
                case ROLE_CONTESTED ->
                    others + " would compete for the role " + role.orElse("") + ", which " + urn + " fills";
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

    /** The roles the agent profiles in force under a request can take, as a write's session reads them. */
    @FunctionalInterface
    public interface RoleFacts {

        /**
         * The roles each agent profile in force under a request can take, its primary role and its alt-roles, with its
         * in-force {@code specializes_from} ancestors.
         *
         * @param query what the document selects, denies and filters
         * @return the roles and ancestors, by profile id
         * @throws ai.speckitty.charter.kernel.domain.CharterRefusal when the closure cannot be resolved
         */
        Map<String, ProfileRoles> roles(InForceQuery query);
    }

    /**
     * The roles an agent profile in force can take and its in-force {@code specializes_from} ancestors, which set its
     * depth.
     *
     * @param roles its primary role and its alt-roles
     * @param ancestors the ids of its in-force ancestors
     */
    public record ProfileRoles(Set<String> roles, Set<String> ancestors) {

        /**
         * Checks and copies the fields.
         *
         * @param roles the roles
         * @param ancestors the ancestors
         */
        public ProfileRoles {
            roles = Set.copyOf(Objects.requireNonNull(roles, "roles"));
            ancestors = Set.copyOf(Objects.requireNonNull(ancestors, "ancestors"));
        }
    }

    /**
     * The established choices a write undermines: empty when the write only adds.
     *
     * @param before the document the write started from: the stored one less its stale ids and unheld pins
     * @param change what the write computed from it
     * @param inForce the in-force resolution of the write's closure
     * @param tensions the tensions in force of the write's closure, asked only when the write puts an artifact in force
     * @param roles the roles of the profiles in force, asked only when the write puts an agent profile in force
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
        InForceAnswer beforeAnswer = inForce.inForce(EffectiveSet.queryOf(before));
        Set<ArtifactRef> established = active(beforeAnswer);
        InForceAnswer after = inForce.inForce(afterQuery);
        for (ArtifactRef ref : established) {
            ArtifactState state = after.states().get(ref);
            if (state == null || state.state() != EffectiveSet.State.ACTIVE) {
                found.putIfAbsent(ref, leftForce(ref, state));
            } else {
                List<ArtifactRef> newOverriders =
                        newConditionalOverriders(beforeAnswer.states().get(ref), state);
                if (!newOverriders.isEmpty()) {
                    found.putIfAbsent(ref, new Undermining(ref, Effect.CONDITIONALLY_OVERRIDDEN, newOverriders));
                }
            }
        }
        Set<ArtifactRef> arrived = active(after);
        arrived.removeAll(established);
        if (!arrived.isEmpty()) {
            conflicts(established, arrived, tensions.tensions(afterQuery)).forEach(found::putIfAbsent);
        }
        if (arrived.stream().anyMatch(ref -> ref.kind() == ArtifactKind.AGENT_PROFILE)) {
            contests(established, arrived, roles.roles(EffectiveSet.queryOf(before)), roles.roles(afterQuery))
                    .forEach(found::putIfAbsent);
        }
        return List.copyOf(found.values());
    }

    /**
     * Each established profile that can take a role an arriving profile can take, with every such competitor; a
     * profile with several contested roles is entered with the first role in order.
     */
    private static Map<ArtifactRef, Undermining> contests(
            Set<ArtifactRef> established,
            Set<ArtifactRef> arrived,
            Map<String, ProfileRoles> rolesBefore,
            Map<String, ProfileRoles> rolesAfter) {
        Map<String, Set<String>> takenBy = new TreeMap<>();
        established.stream()
                .filter(ref -> ref.kind() == ArtifactKind.AGENT_PROFILE)
                .forEach(ref -> rolesOf(rolesBefore, ref.id())
                        .forEach(role -> takenBy.computeIfAbsent(role, _ -> new TreeSet<>())
                                .add(ref.id())));
        Map<ArtifactRef, Undermining> found = new TreeMap<>();
        Map<String, Set<ArtifactRef>> competitors = new TreeMap<>();
        arrived.stream()
                .filter(ref -> ref.kind() == ArtifactKind.AGENT_PROFILE)
                .forEach(ref -> rolesOf(rolesAfter, ref.id()).stream()
                        .filter(takenBy::containsKey)
                        .forEach(role -> competitors
                                .computeIfAbsent(role, _ -> new TreeSet<>())
                                .add(ref)));
        // An established profile whose in-force ancestors change ranks anew against the other established profiles
        // that share a role with it: its depth ranks before routing-priority.
        takenBy.forEach((role, ids) -> ids.stream()
                .filter(id -> !ancestorsOf(rolesBefore, id).equals(ancestorsOf(rolesAfter, id)))
                .forEach(id ->
                        competitors.computeIfAbsent(role, _ -> new TreeSet<>()).add(profile(id))));
        competitors.forEach((role, by) -> takenBy.getOrDefault(role, Set.of()).stream()
                .filter(id -> !(by.size() == 1 && by.contains(profile(id))))
                .forEach(id -> found.putIfAbsent(
                        profile(id),
                        new Undermining(
                                profile(id),
                                Effect.ROLE_CONTESTED,
                                by.stream()
                                        .filter(other -> !other.equals(profile(id)))
                                        .toList(),
                                Optional.of(role)))));
        return found;
    }

    private static Set<String> rolesOf(Map<String, ProfileRoles> roles, String id) {
        ProfileRoles held = roles.get(id);
        return held == null ? Set.of() : held.roles();
    }

    private static Set<String> ancestorsOf(Map<String, ProfileRoles> roles, String id) {
        ProfileRoles held = roles.get(id);
        return held == null ? Set.of() : held.ancestors();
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

    // The overriders with conditions an established artifact has after the write and did not have before it (L22).
    private static List<ArtifactRef> newConditionalOverriders(@Nullable ArtifactState before, ArtifactState after) {
        if (after.reason() != EffectiveSet.Reason.CONDITIONALLY_OVERRIDDEN) {
            return List.of();
        }
        Set<ArtifactRef> had = before != null && before.reason() == EffectiveSet.Reason.CONDITIONALLY_OVERRIDDEN
                ? Set.copyOf(before.overriddenBy())
                : Set.of();
        return after.overriddenBy().stream().filter(ref -> !had.contains(ref)).toList();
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
