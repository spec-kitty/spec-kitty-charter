package ai.speckitty.charter.web;

/**
 * A token lacks a scope that the request's body requires beyond its operation's (ADR-0087 amendment of 2026-12-13),
 * found once the body is read: answered {@code 403 scope_missing} as the guard answers it ({@link ScopeRefusals}).
 */
public final class ScopeMissingException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** The role names required, separated by a space. */
    private final String scopes;

    /**
     * A refusal naming the scopes required.
     *
     * @param scopes the role names required, separated by a space
     */
    public ScopeMissingException(String scopes) {
        super("The token does not hold the scope this request requires: " + scopes + ".");
        this.scopes = scopes;
    }

    /**
     * The scopes required.
     *
     * @return the role names, separated by a space
     */
    public String scopes() {
        return scopes;
    }
}
