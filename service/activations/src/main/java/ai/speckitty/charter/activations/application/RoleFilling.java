package ai.speckitty.charter.activations.application;

import ai.speckitty.charter.activations.domain.EstablishedChoices.RoleChange;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Which roles' fillers a write changes, under the candidates the documents before and after it put in force: the
 * selection of ADR-0069 decision 4, which is the profiles slice's. The compose guarantee (B2-3) asks it for a write by
 * a caller without composing authority that puts an agent profile in force, so a profile that takes over an established
 * profile's role, by tier, depth or {@code routing-priority}, in any context a profile in force declares, is refused
 * like an override. The profiles edge binds the port to that selection.
 */
@FunctionalInterface
public interface RoleFilling {

    /** No selection: no role is judged. For a composition without the profiles edge, and for tests that judge none. */
    RoleFilling NONE = (before, after) -> List.of();

    /**
     * The roles, each in each context asked, whose fillers by role fit differ between two documents, where some profile
     * filled the role before.
     *
     * @param before the candidates of the document the write starts from
     * @param after the candidates of the document the write computed
     * @return the changes
     */
    List<RoleChange> changes(Reader before, Reader after);

    /** One document's profile candidates, as its session reads them. */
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
    }
}
