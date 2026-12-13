package ai.speckitty.charter.packs.infra.api;

import java.util.Arrays;
import java.util.Optional;

/**
 * The scopes a bearer token may hold (ADR-0087): one per authority over the service, named as the contract's security
 * requirements name them. An operation requires at most one; the three operations that say what the service is require
 * none, only a valid token.
 *
 * <ul>
 *   <li>{@link #OFFERING_READ}: read the offering and any pack's content (authority A4, consultation);
 *   <li>{@link #OFFERING_PUBLISH}: put pack content into the offering, change it or remove it (A1, publication);
 *   <li>{@link #ACTIVATION_READ}: read activations and the governance in force (A4);
 *   <li>{@link #ACTIVATION_COMPOSE}: create, replace or delete an activation, which chooses its packs, and undo or
 *       undermine a choice it has established: unselect, exclude, re-activate, replace a kind's selections (A2,
 *       composition and establishment; B2-3);
 *   <li>{@link #ACTIVATION_MODIFY}: add to what is selected within an established closure, without undoing or
 *       undermining an established choice (A3).
 * </ul>
 */
public enum AccessScope {
    /** Read the offering and any pack's content. */
    OFFERING_READ("offering:read"),
    /** Register, change and remove pack content, and poll a registration. */
    OFFERING_PUBLISH("offering:publish"),
    /** Read activations and the governance in force under them. */
    ACTIVATION_READ("activation:read"),
    /**
     * Create, replace and delete an activation (choose the packs it is built on), and unselect, deactivate and
     * reactivate an artifact of it.
     */
    ACTIVATION_COMPOSE("activation:compose"),
    /** Select an artifact of an activation, and apply a preset to it, so long as no established choice is undermined. */
    ACTIVATION_MODIFY("activation:modify");

    private final String wire;

    AccessScope(String wire) {
        this.wire = wire;
    }

    /**
     * The scope as the contract and the configuration spell it.
     *
     * @return the role name, for example {@code offering:read}
     */
    public String wire() {
        return wire;
    }

    /**
     * The scope a configured name spells.
     *
     * @param name the role name, exactly as the contract spells it
     * @return the scope; empty when no scope has that name
     */
    public static Optional<AccessScope> named(String name) {
        return Arrays.stream(values()).filter(scope -> scope.wire.equals(name)).findFirst();
    }
}
