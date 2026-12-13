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

    /** Why the request requires them, a sentence; empty when the operation or its body alone requires them. */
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
     * A refusal naming the scopes required and why.
     *
     * @param scopes the role names required, separated by a space
     * @param reason why the request requires them, a sentence; empty for none
     */
    public ScopeMissingException(String scopes, String reason) {
        super("The token does not hold the scope this request requires: " + scopes + "."
                + (reason.isEmpty() ? "" : " " + reason));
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
     * Why the request requires them.
     *
     * @return a sentence; empty when the operation or its body alone requires them
     */
    public String reason() {
        return reason;
    }
}
