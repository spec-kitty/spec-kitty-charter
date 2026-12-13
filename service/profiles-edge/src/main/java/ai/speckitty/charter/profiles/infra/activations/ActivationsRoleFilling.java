package ai.speckitty.charter.profiles.infra.activations;

import ai.speckitty.charter.activations.application.ProfileCandidates;
import ai.speckitty.charter.activations.application.RoleFilling;
import ai.speckitty.charter.profiles.domain.AgentProfile;
import ai.speckitty.charter.profiles.domain.selection.Fit;
import ai.speckitty.charter.profiles.domain.selection.Pick;
import ai.speckitty.charter.profiles.domain.selection.ProfileSelection;
import ai.speckitty.charter.profiles.domain.selection.SelectionAnswer;
import ai.speckitty.charter.profiles.domain.selection.SelectionContext;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * The activations slice's {@link RoleFilling} over the profiles slice's selection ({@link ProfileSelection}, ADR-0069
 * decision 4): for each role a candidate in force takes, primary or alt-role, the profiles the selection picks by role
 * fit, with no language or framework asked. The compose guarantee (B2-3) compares these before and after a write, so a
 * profile that takes over an established profile's role is refused to a token without {@code activation:compose}.
 * The reserved role {@value AgentProfile#GENERIC_ROLE} is the fallback's and is not judged; a role whose pin or fallback
 * is in conflict is not judged either, since every read of it refuses.
 */
@Component
public final class ActivationsRoleFilling implements RoleFilling {

    /** For Spring, which makes the adapter a bean. */
    public ActivationsRoleFilling() {}

    @Override
    public Map<String, Set<String>> fillers(Function<Optional<String>, ProfileCandidates> candidates) {
        SortedSet<String> roles = new TreeSet<>();
        candidates.apply(Optional.empty()).candidates().stream()
                .map(candidate -> AgentProfile.class.cast(candidate.profile()))
                .forEach(profile -> {
                    roles.add(profile.role());
                    roles.addAll(profile.altRoles());
                });
        roles.remove(AgentProfile.GENERIC_ROLE);
        Map<String, Set<String>> fillers = new TreeMap<>();
        for (String role : roles) {
            ProfileCandidates read = candidates.apply(Optional.of(role));
            if (read.pin() instanceof ProfileCandidates.Pin.Conflict
                    || read.fallback() instanceof ProfileCandidates.Fallback.Conflict) {
                continue;
            }
            SelectionAnswer answer = ProfileSelection.select(
                    role, SelectionContext.NONE, ActivationsSelectionCandidates.candidates(read));
            if (answer instanceof SelectionAnswer.Matched matched) {
                Set<String> byFit = matched.picks().stream()
                        .filter(pick -> pick.fit() != Fit.FALLBACK)
                        .map(Pick::profileId)
                        .collect(Collectors.toCollection(TreeSet::new));
                if (!byFit.isEmpty()) {
                    fillers.put(role, byFit);
                }
            }
        }
        return fillers;
    }
}
