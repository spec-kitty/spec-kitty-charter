package ai.speckitty.charter.web;

import ai.speckitty.charter.api.model.Problem;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.transport.ScopeMissingException;
import java.util.Collection;
import org.springframework.http.HttpStatus;
import org.springframework.web.context.request.RequestAttributes;

/**
 * The {@code 403 scope_missing} of a token that lacks a scope (ADR-0087 decision 6), built one way for the guard, which
 * judges the scope of an operation by its method and path, and for a request whose scope also depends on what it asks
 * (an {@code applyActivationPreset} with {@code replace: true}, ADR-0087 amendment of 2026-12-13, and a modifying write
 * whose effect would undermine an established choice, the B2-3 compose guarantee: each also needs
 * {@code activation:compose}). The guard records the scopes of the token it accepted in a request attribute
 * ({@link #HELD_ATTRIBUTE}); such a check reads it there.
 */
public final class ScopeRefusals {

    /**
     * The request attribute the guard sets: the role names the accepted token holds, a {@code Collection} of strings.
     * Without a configured token (the development flag) it holds every scope. A request it is absent from holds none.
     */
    public static final String HELD_ATTRIBUTE = "ai.speckitty.charter.held-scopes";

    private static final String BEARER = "Bearer";

    private ScopeRefusals() {}

    /**
     * The {@code WWW-Authenticate} challenge of the refusal (RFC 6750, section 3.1).
     *
     * @param names the role names the operation requires, separated by a space
     * @return the header value
     */
    public static String challenge(String names) {
        return BEARER + " error=\"insufficient_scope\", scope=\"" + names + "\"";
    }

    /**
     * The {@code Problem} body of the refusal: the code {@code scope_missing}, and a detail that names the scopes.
     *
     * @param names the role names the operation requires, separated by a space
     * @return the body
     */
    public static Problem problem(String names) {
        return problem(names, "");
    }

    /**
     * The {@code Problem} body of the refusal, with its own detail when the request's effect, not its operation, needs
     * the scopes: an operation's wording would say the operation requires a scope it does not declare.
     *
     * @param names the role names the request requires, separated by a space
     * @param reason the detail of a refusal the request's effect calls for; empty for the operation's wording
     * @return the body
     */
    public static Problem problem(String names, String reason) {
        Problem problem = new Problem(Problems.title(HttpStatus.FORBIDDEN), HttpStatus.FORBIDDEN.value());
        problem.setCode(RefusalCode.SCOPE_MISSING.token());
        problem.setDetail(
                reason.isEmpty()
                        ? "The token does not hold the scope this operation requires: " + names + "."
                        : reason);
        return problem;
    }

    /**
     * Whether the token the guard accepted holds {@code scope}.
     *
     * @param request the request's attributes, where the guard recorded the token's scopes
     * @param scope the role name
     * @return true when the guard recorded it for the token; false when it did not, or recorded no scopes
     */
    public static boolean holds(RequestAttributes request, String scope) {
        Object held = request.getAttribute(HELD_ATTRIBUTE, RequestAttributes.SCOPE_REQUEST);
        return held instanceof Collection<?> names && names.contains(scope);
    }

    /**
     * Refuses the request unless the token the guard accepted holds {@code scope}.
     *
     * @param request the request's attributes, where the guard recorded the token's scopes
     * @param scope the role name the request also requires
     * @throws ScopeMissingException when the token does not hold it, or no token's scopes were recorded
     */
    public static void require(RequestAttributes request, String scope) {
        if (!holds(request, scope)) {
            throw new ScopeMissingException(scope);
        }
    }
}
