package ai.speckitty.charter.activations.application;

import ai.speckitty.charter.activations.domain.Applicability;
import ai.speckitty.charter.activations.domain.EstablishedChoices.RoleChange;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Which roles' fillers a write changes, under the candidates the documents before and after it put in force: the
 * selection of ADR-0069 decision 4 as ADR-0078 and I-1 A2 rule it, which is the profiles slice's. The compose guarantee
 * (B2-3) asks it for a write by a caller without composing authority that puts an agent profile in force, so a profile
 * that takes over an established profile's role, by applicability, tier, depth or {@code routing-priority}, in any
 * environment a request may state, is refused like an override. The profiles edge binds the port to that selection.
 */
@FunctionalInterface
public interface RoleFilling {

    /** No selection: no role is judged. For a composition without the profiles edge, and for tests that judge none. */
    RoleFilling NONE = (before, after) -> List.of();

    /**
     * The roles, each in each environment asked, whose fillers by role fit differ between two documents, where some
     * profile filled the role before.
     *
     * @param before the candidates of the document the write starts from
     * @param after the candidates of the document the write computed
     * @return the changes
     */
    List<RoleChange> changes(Reader before, Reader after);

    /** One document's profile candidates, as its session reads them, and their marks, as a selection read marks them. */
    interface Reader {

        /**
         * The candidates in force, with the fallback and no pin.
         *
         * @return the candidates of no role
         */
        ProfileCandidates any();

        /**
         * The candidates of several roles, read at once.
         *
         * @param roles the roles
         * @return each role's candidates, pin and fallback
         */
        Map<String, ProfileCandidates> roles(Set<String> roles);

        /**
         * A candidate's own applicability conditions, each facet qualified.
         *
         * @param candidate the candidate
         * @return its conditions; empty when it pertains everywhere
         */
        List<Applicability.Condition> conditions(ProfileCandidates.Candidate candidate);

        /**
         * Each candidate's mark in the environment the document establishes and a request states, as a selection read
         * marks it (I-1 A2 with L22); a candidate that carries none is absent.
         *
         * @param candidates the candidates, the fallback included
         * @param requested the request's facts, by qualified facet
         * @return the marks, by profile id
         */
        Map<String, Applicability> marks(
                List<ProfileCandidates.Candidate> candidates, Map<String, ? extends Collection<String>> requested);
    }
}
