package ai.speckitty.charter.activations.application;

/**
 * Whether the caller of an activation write holds composing authority ({@code activation:compose}, ADR-0087's A2) beside
 * the scope its operation requires. A write that holds only modification authority ({@code activation:modify}, A3) may
 * add to what the activation has established and may not undo or undermine it (B2-3, the compose guarantee):
 * {@link ActivationWrites#commit} judges that by the write's effect when this answers false. The inbound adapter binds
 * the port to the scopes the guard recorded for the request's token.
 */
@FunctionalInterface
public interface WriteAuthority {

    /** A caller that holds composing authority, as the service's own token does: no write is judged by its effect. */
    WriteAuthority COMPOSING = () -> true;

    /** A caller that holds modification authority alone: every write is judged by its effect. */
    WriteAuthority MODIFYING = () -> false;

    /**
     * Whether the caller holds {@code activation:compose}.
     *
     * @return true when it does
     */
    boolean composes();
}
