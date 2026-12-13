package ai.speckitty.charter.kernel.transport;

/**
 * A token lacks a scope that the request requires beyond its operation's (ADR-0087), found once the request is read: a
 * replacing preset's body (amendment of 2026-12-13), or a write under {@code activation:modify} whose effect would
 * undermine a choice the activation has established (B2-3, the compose guarantee). Answered {@code 403 scope_missing}
 * as the guard answers it, with {@code WWW-Authenticate: Bearer error="insufficient_scope"} naming the scope.
 */
public final class ScopeMissingException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** The role names required, separated by a space. */
    private final String scopes;

    /**
     * The whole detail of a refusal the request's effect, not its operation, calls for; empty when the operation or its
     * body requires the scopes, whose detail names the operation.
     */
    private final String reason;

    /**
     * A refusal naming the scopes required.
     *
     * @param scopes the role names required, separated by a space
     */
    public ScopeMissingException(String scopes) {
        this(scopes, "");
    }

    /**
     * A refusal naming the scopes required, with its own detail.
     *
     * @param scopes the role names required, separated by a space
     * @param reason the detail, which says why the request requires them; empty for the operation's wording
     */
    public ScopeMissingException(String scopes, String reason) {
        super(reason.isEmpty() ? "The token does not hold the scope this request requires: " + scopes + "." : reason);
        this.scopes = scopes;
        this.reason = reason;
    }

    /**
     * The scopes required.
     *
     * @return the role names, separated by a space
     */
    public String scopes() {
        return scopes;
    }

    /**
     * The detail of a refusal the request's effect calls for.
     *
     * @return the detail; empty when the operation or its body requires the scopes
     */
    public String reason() {
        return reason;
    }
}
