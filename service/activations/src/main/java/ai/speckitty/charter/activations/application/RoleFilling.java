package ai.speckitty.charter.activations.application;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * Which agent profiles fill each role, under the candidates one document's request puts in force: the selection of
 * ADR-0069 decision 4, which is the profiles slice's. The compose guarantee (B2-3) asks it before and after a write by a
 * caller without composing authority that puts an agent profile in force, so a profile that takes over an established
 * profile's role, by tier, depth or {@code routing-priority}, is refused like an override. The profiles edge binds the
 * port to that selection.
 */
@FunctionalInterface
public interface RoleFilling {

    /** No selection: no role is judged. For a composition without the profiles edge, and for tests that judge none. */
    RoleFilling NONE = candidates -> Map.of();

    /**
     * The profiles that fill each role a candidate in force takes, by role fit, with no language or framework asked; a
     * role only the fallback fills, or one whose pin or fallback is in conflict, is absent.
     *
     * @param candidates the candidates, pin and fallback in force for an asked role; empty asks for no role
     * @return the ids of the filling profiles, by role
     */
    Map<String, Set<String>> fillers(Function<Optional<String>, ProfileCandidates> candidates);
}
