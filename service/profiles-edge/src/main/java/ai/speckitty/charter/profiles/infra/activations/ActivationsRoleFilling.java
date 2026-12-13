package ai.speckitty.charter.profiles.infra.activations;

import ai.speckitty.charter.activations.application.ProfileCandidates;
import ai.speckitty.charter.activations.application.RoleFilling;
import ai.speckitty.charter.activations.domain.Applicability;
import ai.speckitty.charter.activations.domain.EstablishedChoices.RoleChange;
import ai.speckitty.charter.profiles.domain.AgentProfile;
import ai.speckitty.charter.profiles.domain.selection.Candidates;
import ai.speckitty.charter.profiles.domain.selection.ConditionMark;
import ai.speckitty.charter.profiles.domain.selection.Fit;
import ai.speckitty.charter.profiles.domain.selection.Pick;
import ai.speckitty.charter.profiles.domain.selection.ProfileSelection;
import ai.speckitty.charter.profiles.domain.selection.SelectionAnswer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

/**
 * The activations slice's {@link RoleFilling} over the profiles slice's selection ({@link ProfileSelection}, ADR-0069
 * decision 4 as ADR-0078 and I-1 A2 rule it). Each document's candidates are read once for no role and once for every
 * role at once; then, for each role a candidate in force before or after takes, primary or alt-role, and each
 * environment asked, the profiles the selection picks by role fit are compared, each candidate marked in that
 * environment as a selection read marks it.
 *
 * <p>The environments are those a request may state over the facets the candidates' applicability conditions name: the
 * activation's established facts alone, then each combination of, per such facet, nothing stated or one value a
 * condition names. A profile whose conditions hold is preferred to one whose facet is unstated, so a profile that takes a
 * role over only where a request states its facets, one facet or several, is judged where it does.
 *
 * <p>Not judged: the reserved role {@value AgentProfile#GENERIC_ROLE}, which is the fallback's; a role whose pin or
 * fallback is in conflict, or whose pin a pack overrides with a version that is not human-performed
 * ({@code role_pin_overridden}), before or after, since every read of it refuses; and a pick of the fallback, which no
 * role fit made, so a role only the fallback filled is no established choice.
 */
@Component
public final class ActivationsRoleFilling implements RoleFilling {

    /** For Spring, which makes the adapter a bean. */
    public ActivationsRoleFilling() {}

    @Override
    public List<RoleChange> changes(Reader before, Reader after) {
        ProfileCandidates wasAny = before.any();
        ProfileCandidates nowAny = after.any();
        SortedSet<String> roles = new TreeSet<>();
        Stream.concat(wasAny.candidates().stream(), nowAny.candidates().stream())
                .map(candidate -> AgentProfile.class.cast(candidate.profile()))
                .forEach(profile -> {
                    roles.add(profile.role());
                    roles.addAll(profile.altRoles());
                });
        roles.remove(AgentProfile.GENERIC_ROLE);
        Map<String, ProfileCandidates> was = before.roles(roles);
        Map<String, ProfileCandidates> now = after.roles(roles);
        List<ProfileCandidates.Candidate> wasMarked = marked(wasAny, was);
        List<ProfileCandidates.Candidate> nowMarked = marked(nowAny, now);
        SortedMap<String, SortedSet<String>> named = new TreeMap<>();
        wasMarked.forEach(candidate -> named(before.conditions(candidate), named));
        nowMarked.forEach(candidate -> named(after.conditions(candidate), named));
        Map<SortedMap<String, SortedSet<String>>, String> environments = environments(named);
        List<RoleChange> changes = new ArrayList<>();
        environments.forEach((requested, label) -> {
            Map<String, ConditionMark> wasMarks = marks(before.marks(wasMarked, requested));
            Map<String, ConditionMark> nowMarks = marks(after.marks(nowMarked, requested));
            for (String role : roles) {
                ProfileCandidates wasRead = was.get(role);
                ProfileCandidates nowRead = now.get(role);
                if (wasRead == null || nowRead == null || refused(wasRead) || refused(nowRead)) {
                    continue;
                }
                Set<String> filled = byFit(role, ActivationsSelectionCandidates.candidates(wasRead, wasMarks));
                Set<String> fills = byFit(role, ActivationsSelectionCandidates.candidates(nowRead, nowMarks));
                if (!filled.isEmpty() && !fills.equals(filled)) {
                    changes.add(new RoleChange(role, label, filled, fills));
                }
            }
        });
        return changes;
    }

    /** Every candidate a document's reads hold, the fallback included, each once. */
    private static List<ProfileCandidates.Candidate> marked(
            ProfileCandidates any, Map<String, ProfileCandidates> roles) {
        Map<String, ProfileCandidates.Candidate> marked = new LinkedHashMap<>();
        Stream.concat(Stream.of(any), roles.values().stream()).forEach(read -> {
            read.candidates().forEach(candidate -> marked.putIfAbsent(candidate.id(), candidate));
            if (read.fallback() instanceof ProfileCandidates.Fallback.Held held) {
                marked.putIfAbsent(held.profile().id(), held.profile());
            }
        });
        return List.copyOf(marked.values());
    }

    /** The facets the conditions name, each with the values they name. */
    private static void named(List<Applicability.Condition> conditions, SortedMap<String, SortedSet<String>> named) {
        conditions.forEach(condition ->
                named.computeIfAbsent(condition.facet(), _ -> new TreeSet<>()).addAll(condition.values()));
    }

    /**
     * The established facts alone, then each combination of, per named facet, nothing stated or one named value, with
     * the label the refusal gives it.
     */
    private static Map<SortedMap<String, SortedSet<String>>, String> environments(
            SortedMap<String, SortedSet<String>> named) {
        List<SortedMap<String, SortedSet<String>>> combinations = new ArrayList<>();
        combinations.add(new TreeMap<>());
        named.forEach((facet, values) -> {
            List<SortedMap<String, SortedSet<String>>> grown = new ArrayList<>();
            for (SortedMap<String, SortedSet<String>> combination : combinations) {
                grown.add(combination);
                for (String value : values) {
                    SortedMap<String, SortedSet<String>> stated = new TreeMap<>(combination);
                    stated.put(facet, new TreeSet<>(Set.of(value)));
                    grown.add(stated);
                }
            }
            combinations.clear();
            combinations.addAll(grown);
        });
        Map<SortedMap<String, SortedSet<String>>, String> environments = new LinkedHashMap<>();
        combinations.forEach(stated -> environments.put(stated, label(stated)));
        return environments;
    }

    private static String label(SortedMap<String, SortedSet<String>> stated) {
        if (stated.isEmpty()) {
            return "";
        }
        return "env "
                + stated.entrySet().stream()
                        .map(fact -> fact.getKey() + ":" + String.join(",", fact.getValue()))
                        .collect(Collectors.joining(", "));
    }

    private static Map<String, ConditionMark> marks(Map<String, Applicability> marks) {
        Map<String, ConditionMark> converted = new LinkedHashMap<>();
        marks.forEach((profileId, mark) -> converted.put(profileId, ActivationsSelectionCandidates.mark(mark)));
        return converted;
    }

    /** Whether every selection read of the role refuses, so its candidates cannot be judged. */
    private static boolean refused(ProfileCandidates read) {
        return read.pin() instanceof ProfileCandidates.Pin.Conflict
                || read.pin() instanceof ProfileCandidates.Pin.Overridden
                || read.fallback() instanceof ProfileCandidates.Fallback.Conflict;
    }

    /** The profiles the selection picks for a role by role fit; empty for the fallback, an unsuitable pin or no match. */
    private static Set<String> byFit(String role, Candidates candidates) {
        if (ProfileSelection.select(role, candidates) instanceof SelectionAnswer.Matched matched) {
            return matched.picks().stream()
                    .filter(pick -> pick.fit() != Fit.FALLBACK)
                    .map(Pick::profileId)
                    .collect(Collectors.toCollection(TreeSet::new));
        }
        return Set.of();
    }
}
