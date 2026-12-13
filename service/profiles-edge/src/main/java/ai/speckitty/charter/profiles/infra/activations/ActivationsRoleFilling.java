package ai.speckitty.charter.profiles.infra.activations;

import ai.speckitty.charter.activations.application.ProfileCandidates;
import ai.speckitty.charter.activations.application.RoleFilling;
import ai.speckitty.charter.activations.domain.EstablishedChoices.RoleChange;
import ai.speckitty.charter.profiles.domain.AgentProfile;
import ai.speckitty.charter.profiles.domain.SpecializationContext;
import ai.speckitty.charter.profiles.domain.selection.Candidates;
import ai.speckitty.charter.profiles.domain.selection.Fit;
import ai.speckitty.charter.profiles.domain.selection.Pick;
import ai.speckitty.charter.profiles.domain.selection.ProfileSelection;
import ai.speckitty.charter.profiles.domain.selection.SelectionAnswer;
import ai.speckitty.charter.profiles.domain.selection.SelectionContext;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

/**
 * The activations slice's {@link RoleFilling} over the profiles slice's selection ({@link ProfileSelection}, ADR-0069
 * decision 4). Each document's candidates are read once for no role and once for every role at once; then, for each
 * role a candidate in force before or after takes, primary or alt-role, and each context asked, the profiles the
 * selection picks by role fit are compared. The contexts are: nothing asked, each language and each framework a
 * candidate in force before or after declares, and each pair of a declared language and a declared framework, since a
 * specialization that declares one is a candidate only when it is asked and none it declares is contradicted
 * ({@code ProfileSelection}'s context filter).
 *
 * <p>Not judged: the reserved role {@value AgentProfile#GENERIC_ROLE}, which is the fallback's; a role whose pin or
 * fallback is in conflict, or whose pin a pack overrides with a version that is not human-performed
 * ({@code role_pin_overridden}), before or after, since every read of it refuses; and a pick of the fallback, which no role
 * fit made, so a role only the fallback filled is no established choice.
 */
@Component
public final class ActivationsRoleFilling implements RoleFilling {

    /** For Spring, which makes the adapter a bean. */
    public ActivationsRoleFilling() {}

    @Override
    public List<RoleChange> changes(Reader before, Reader after) {
        List<AgentProfile> profiles = Stream.concat(
                        before.any().candidates().stream(), after.any().candidates().stream())
                .map(candidate -> AgentProfile.class.cast(candidate.profile()))
                .toList();
        SortedSet<String> roles = new TreeSet<>();
        profiles.forEach(profile -> {
            roles.add(profile.role());
            roles.addAll(profile.altRoles());
        });
        roles.remove(AgentProfile.GENERIC_ROLE);
        Map<SelectionContext, String> contexts = contexts(profiles);
        Map<String, ProfileCandidates> was = before.roles(roles);
        Map<String, ProfileCandidates> now = after.roles(roles);
        List<RoleChange> changes = new ArrayList<>();
        for (String role : roles) {
            ProfileCandidates wasRead = was.get(role);
            ProfileCandidates nowRead = now.get(role);
            if (wasRead == null || nowRead == null || refused(wasRead) || refused(nowRead)) {
                continue;
            }
            Candidates wasCandidates = ActivationsSelectionCandidates.candidates(wasRead);
            Candidates nowCandidates = ActivationsSelectionCandidates.candidates(nowRead);
            contexts.forEach((context, label) -> {
                Set<String> filled = byFit(role, context, wasCandidates);
                Set<String> fills = byFit(role, context, nowCandidates);
                if (!filled.isEmpty() && !fills.equals(filled)) {
                    changes.add(new RoleChange(role, label, filled, fills));
                }
            });
        }
        return changes;
    }

    /**
     * Nothing asked, then each declared language, each declared framework and each pair of them, with the label the
     * refusal gives it. The sets are small: the languages and frameworks the profiles in force declare.
     */
    private static Map<SelectionContext, String> contexts(List<AgentProfile> profiles) {
        SortedSet<String> languages = new TreeSet<>();
        SortedSet<String> frameworks = new TreeSet<>();
        profiles.stream().map(AgentProfile::specializationContext).forEach((SpecializationContext declared) -> {
            languages.addAll(declared.languages());
            frameworks.addAll(declared.frameworks());
        });
        Map<SelectionContext, String> contexts = new LinkedHashMap<>();
        contexts.put(SelectionContext.NONE, "");
        languages.forEach(language ->
                contexts.put(new SelectionContext(Optional.of(language), Optional.empty()), "language " + language));
        frameworks.forEach(framework ->
                contexts.put(new SelectionContext(Optional.empty(), Optional.of(framework)), "framework " + framework));
        languages.forEach(language -> frameworks.forEach(framework -> contexts.put(
                new SelectionContext(Optional.of(language), Optional.of(framework)),
                "language " + language + ", framework " + framework)));
        return contexts;
    }

    /** Whether every selection read of the role refuses, so its candidates cannot be judged. */
    private static boolean refused(ProfileCandidates read) {
        return read.pin() instanceof ProfileCandidates.Pin.Conflict
                || read.pin() instanceof ProfileCandidates.Pin.Overridden
                || read.fallback() instanceof ProfileCandidates.Fallback.Conflict;
    }

    /** The profiles the selection picks for a role in a context by role fit; empty for the fallback or no match. */
    private static Set<String> byFit(String role, SelectionContext context, Candidates candidates) {
        if (ProfileSelection.select(role, context, candidates) instanceof SelectionAnswer.Matched matched) {
            return matched.picks().stream()
                    .filter(pick -> pick.fit() != Fit.FALLBACK)
                    .map(Pick::profileId)
                    .collect(Collectors.toCollection(TreeSet::new));
        }
        return Set.of();
    }
}
