package ai.speckitty.charter.profiles.domain.selection;

import ai.speckitty.charter.profiles.domain.AgentProfile;
import ai.speckitty.charter.profiles.domain.RoleFit;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Which in-force profile fills a role: ADR-0069 decision 4's order, as ADR-0078 rules it (D2 to D4). Every filter runs
 * before the tier is picked:
 *
 * <ol>
 *   <li>reserved roles: {@code generic} is refused; {@code operator} never falls back, and keeps human-performed
 *       candidates only: the entity already refuses an agent-performed profile that takes {@code operator}
 *       ({@link AgentProfile#OPERATOR_ROLE_HUMAN_ONLY}), so role fit alone leaves only humans and no filter repeats it;
 *   <li>pin: only the pinned profile and its in-force specializations;
 *   <li>performer: a human-performed candidate only for {@code operator}, or as the pinned profile or one of its
 *       specializations; when the pinned profile is human-performed, only human-performed candidates (#707, #713);
 *   <li>role fit: a candidate that takes the role, as primary or alt-role;
 *   <li>applicability (I-1 §3.1, A2): a candidate inapplicable in the asked environment is never selected, and an
 *       applicable one is preferred to an undetermined one, each marked as the effective reads mark it: the
 *       undetermined ones remain only when no applicable one does. Through a pin, the pinned profile and its
 *       specializations are ranked alike. When the pinned profile took the role and every candidate that took it is
 *       inapplicable, the answer is
 *       {@link SelectionAnswer.PinUnsuitable}: the pin is the adopter's established allocation, so it is kept as the
 *       constraint, never answered as a suitable pick and never passed over for another profile or the fallback (the
 *       Architect's ruling on #747, I-1 §3.1; ADR-0078 decision 4). A pin to a profile out of force behaves as
 *       before;
 *   <li>tier: the best role fit;
 *   <li>depth: the longest in-force chain;
 *   <li>priority: the highest {@code routing-priority}, absent counting as {@value #DEFAULT_ROUTING_PRIORITY};
 *   <li>tie: every candidate left, sorted by closure position then id;
 *   <li>none: an unsuitable pin when the pinned profile took the role, else the fallback, or no match; never the
 *       fallback under such a pin, for {@code operator}, for a role pinned to a human, or when the fallback is itself
 *       inapplicable. Where an overrider with conditions replaces the fallback, the overrider that applies is answered
 *       in its place, as the fallback, when it is agent-performed (provisional, 2026-12-13).
 * </ol>
 *
 * <p>Every candidate that takes the role is answered as {@link Considered}, with what became of it. The answer is a
 * deterministic proposal: it judges no suitability beyond the marks and grants no permission.
 *
 * <p>The pinned profile is never among the tied: a surviving specialization of it is deeper, so ADR-0032 decision 9's
 * pin tie-break is unreachable and has no branch here. Selection reads each candidate's declared fields only (D6).
 */
public final class ProfileSelection {

    /** The {@code routing-priority} the schema reads when a profile declares none. */
    public static final int DEFAULT_ROUTING_PRIORITY = 50;

    private static final Comparator<Scored> TIE_ORDER = Comparator.<Scored>comparingInt(
                    scored -> scored.candidate().closurePosition())
            .thenComparing(scored -> scored.candidate().profileId());

    private ProfileSelection() {}

    /**
     * Selects the profile that fills a role.
     *
     * @param role the asked role
     * @param candidates the candidates, pin and fallback in force, each marked in the asked environment
     * @return the picked profiles, the fallback, an unsuitable pin, or no match, and every candidate judged for the role
     * @throws IllegalArgumentException when the role is the reserved {@value AgentProfile#GENERIC_ROLE}
     */
    public static SelectionAnswer select(String role, Candidates candidates) {
        Objects.requireNonNull(role, "role");
        Objects.requireNonNull(candidates, "candidates");
        if (AgentProfile.GENERIC_ROLE.equals(role)) {
            throw new IllegalArgumentException(
                    "The role " + AgentProfile.GENERIC_ROLE + " is served only as a fallback.");
        }
        boolean operator = AgentProfile.OPERATOR_ROLE.equals(role);
        List<SelectionCandidate> taking = candidates.candidates().stream()
                .filter(pinned(candidates))
                .filter(performer(operator, candidates))
                .filter(candidate -> candidate.profile().roleFit(role).fits())
                .toList();
        List<Scored> left = byPriority(byDepth(byTier(byApplicability(taking).stream()
                .map(candidate -> new Scored(candidate, candidate.profile().roleFit(role)))
                .toList())));
        List<Considered> considered = considered(taking, left);
        if (!left.isEmpty()) {
            return matched(left, considered);
        }
        Optional<Considered> pin = considered.stream()
                .filter(profile -> candidates
                        .pin()
                        .map(Candidates.Pin::profileId)
                        .filter(profile.profileId()::equals)
                        .isPresent())
                .findFirst();
        if (pin.isPresent()) {
            return new SelectionAnswer.PinUnsuitable(pin.orElseThrow(), considered);
        }
        if (operator) {
            return new SelectionAnswer.NoMatch(SelectionAnswer.NoMatch.Reason.OPERATOR, considered);
        }
        if (candidates.pinnedToHuman()) {
            return new SelectionAnswer.NoMatch(SelectionAnswer.NoMatch.Reason.PINNED_TO_HUMAN, considered);
        }
        return fallback(candidates, considered);
    }

    /**
     * Selects the profile of a step that names no role (FR-012): any role may act on it, and no pin or role fit narrows
     * the candidates, so the answer is step 10's, the fallback in force (ADR-0068). The step-keyed selection of a step
     * that names a role is {@link #select} with that role.
     *
     * @param candidates the candidates, pin and fallback in force
     * @return the fallback, or no match when none is in force or it is inapplicable
     */
    public static SelectionAnswer selectForAnyRole(Candidates candidates) {
        Objects.requireNonNull(candidates, "candidates");
        return fallback(candidates, List.of());
    }

    // Step 2: a pin keeps the pinned profile and its in-force specializations.
    private static Predicate<SelectionCandidate> pinned(Candidates candidates) {
        return candidate -> candidates.pin().isEmpty()
                || candidates.isPinned(candidate)
                || candidates.isPinnedSpecialization(candidate);
    }

    // Step 3: a role pinned to a human stays with a human, so only a human-performed candidate is kept: the pinned
    // profile, or a human specialization of it (ADR-0078 decisions 3 and 4, ADR-0032 decision 4; #707, #713).
    // Otherwise a human performs only the operator role, or a role through a pin: as the pinned profile or one of its
    // specializations.
    private static Predicate<SelectionCandidate> performer(boolean operator, Candidates candidates) {
        if (candidates.pinnedToHuman()) {
            return candidate -> candidate.profile().humanPerformed();
        }
        return candidate -> operator
                || !candidate.profile().humanPerformed()
                || candidates.isPinned(candidate)
                || candidates.isPinnedSpecialization(candidate);
    }

    // Step 5 (I-1 §3.1, A2, E1's ruling (iii)): the applicable candidates when any is left, else the undetermined ones,
    // the pinned profile and its specializations ranked alike; none when every candidate is inapplicable.
    private static List<SelectionCandidate> byApplicability(List<SelectionCandidate> taking) {
        boolean anyApplicable = taking.stream().anyMatch(candidate -> candidate.applicable() == Applicable.APPLICABLE);
        Applicable kept = anyApplicable ? Applicable.APPLICABLE : Applicable.UNDETERMINED;
        return taking.stream()
                .filter(candidate -> candidate.applicable() == kept)
                .toList();
    }

    // Every candidate that took the role, with what became of it, in the tie order.
    private static List<Considered> considered(List<SelectionCandidate> taking, List<Scored> left) {
        Set<String> picked =
                left.stream().map(scored -> scored.candidate().profileId()).collect(Collectors.toSet());
        return taking.stream()
                .sorted(Comparator.comparingInt(SelectionCandidate::closurePosition)
                        .thenComparing(SelectionCandidate::profileId))
                .map(candidate -> new Considered(
                        candidate.profileId(), candidate.pack(), candidate.applicable(), outcome(candidate, picked)))
                .toList();
    }

    // An inapplicable profile is never answered, the pinned one included; any other one left unanswered came after.
    private static Considered.Outcome outcome(SelectionCandidate candidate, Set<String> picked) {
        if (picked.contains(candidate.profileId())) {
            return Considered.Outcome.PICKED;
        }
        return candidate.applicable() == Applicable.INAPPLICABLE
                ? Considered.Outcome.INAPPLICABLE
                : Considered.Outcome.OUTRANKED;
    }

    // Step 6: the best role fit left.
    private static List<Scored> byTier(List<Scored> scored) {
        RoleFit best = scored.stream()
                .map(Scored::fit)
                .reduce(RoleFit.NONE, (kept, next) -> next.outranks(kept) ? next : kept);
        return scored.stream().filter(candidate -> candidate.fit() == best).toList();
    }

    // Step 7: the longest in-force chain.
    private static List<Scored> byDepth(List<Scored> scored) {
        int deepest = scored.stream()
                .mapToInt(candidate -> candidate.candidate().depth())
                .max()
                .orElse(0);
        return scored.stream()
                .filter(candidate -> candidate.candidate().depth() == deepest)
                .toList();
    }

    // Step 8: the highest routing priority, absent counting as the default.
    private static List<Scored> byPriority(List<Scored> scored) {
        int highest = scored.stream().mapToInt(ProfileSelection::priority).max().orElse(0);
        return scored.stream()
                .filter(candidate -> priority(candidate) == highest)
                .toList();
    }

    private static int priority(Scored scored) {
        return scored.candidate().profile().routingPriority().orElse(DEFAULT_ROUTING_PRIORITY);
    }

    // Step 9: one pick, or every tied one in closure order, then by id.
    private static SelectionAnswer matched(List<Scored> left, List<Considered> considered) {
        List<Pick> picks = left.stream()
                .sorted(TIE_ORDER)
                .map(scored -> new Pick(
                        scored.candidate().profileId(),
                        scored.candidate().pack(),
                        Fit.of(scored.fit()),
                        scored.candidate().applicable()))
                .toList();
        return new SelectionAnswer.Matched(picks, picks.size() > 1, considered);
    }

    // Step 10: the fallback, with its mark; never an inapplicable one (I-1 §3.1). Where an overrider with conditions
    // replaces it (L22's replacedBy), the overrider that applies is answered in its place, as the fallback, when it is
    // agent-performed (provisional, 2026-12-13). Operator and a role pinned to a human never reach this step (see
    // select): the fallback is agent-performed, and so is any replacement answered for it.
    private static SelectionAnswer fallback(Candidates candidates, List<Considered> considered) {
        Optional<SelectionCandidate> fallback = candidates.fallback();
        if (fallback.isEmpty()) {
            return new SelectionAnswer.NoMatch(SelectionAnswer.NoMatch.Reason.NO_FALLBACK, considered);
        }
        SelectionCandidate held = fallback.orElseThrow();
        if (held.applicable() == Applicable.INAPPLICABLE) {
            held = replacement(held, candidates).orElse(held);
        }
        if (held.applicable() == Applicable.INAPPLICABLE) {
            return new SelectionAnswer.NoMatch(SelectionAnswer.NoMatch.Reason.FALLBACK_INAPPLICABLE, considered);
        }
        return new SelectionAnswer.Matched(
                List.of(new Pick(held.profileId(), held.pack(), Fit.FALLBACK, held.applicable())), false, considered);
    }

    // The in-force overrider that replaces a fallback here: along the replacedBy chain to its top, which is answered
    // only when it applies (not merely undetermined) and is agent-performed.
    private static Optional<SelectionCandidate> replacement(SelectionCandidate fallback, Candidates candidates) {
        Set<String> seen = new HashSet<>();
        Optional<String> next = fallback.replacedBy();
        while (next.isPresent() && seen.add(next.orElseThrow())) {
            String id = next.orElseThrow();
            Optional<SelectionCandidate> overrider = candidates.candidates().stream()
                    .filter(candidate -> candidate.profileId().equals(id))
                    .findFirst();
            if (overrider.isEmpty()) {
                return Optional.empty();
            }
            SelectionCandidate found = overrider.orElseThrow();
            if (found.applicable() == Applicable.APPLICABLE) {
                return found.profile().humanPerformed() ? Optional.empty() : overrider;
            }
            next = found.replacedBy();
        }
        return Optional.empty();
    }

    private record Scored(SelectionCandidate candidate, RoleFit fit) {}
}
