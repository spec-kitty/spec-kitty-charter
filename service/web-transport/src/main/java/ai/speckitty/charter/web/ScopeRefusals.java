package ai.speckitty.charter.web;

import ai.speckitty.charter.api.model.Problem;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import java.util.Collection;
import org.springframework.http.HttpStatus;
import org.springframework.web.context.request.RequestAttributes;

/**
 * The {@code 403 scope_missing} of a token that lacks a scope (ADR-0087 decision 6), built one way for the guard, which
 * judges the scope of an operation by its method and path, and for an operation whose scope also depends on its body
 * (an {@code applyActivationPreset} with {@code replace: true} also needs {@code activation:compose}, ADR-0087 amendment
 * of 2026-12-13). The guard records the scopes of the token it accepted in a request attribute
 * ({@link #HELD_ATTRIBUTE}); a body-dependent check reads it there.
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
        Problem problem = new Problem(Problems.title(HttpStatus.FORBIDDEN), HttpStatus.FORBIDDEN.value());
        problem.setCode(RefusalCode.SCOPE_MISSING.token());
        problem.setDetail("The token does not hold the scope this operation requires: " + names + ".");
        return problem;
    }

    /**
     * Refuses the request unless the token the guard accepted holds {@code scope}.
     *
     * @param request the request's attributes, where the guard recorded the token's scopes
     * @param scope the role name the request also requires
     * @throws ScopeMissingException when the token does not hold it, or no token's scopes were recorded
     */
    public static void require(RequestAttributes request, String scope) {
        Object held = request.getAttribute(HELD_ATTRIBUTE, RequestAttributes.SCOPE_REQUEST);
        if (!(held instanceof Collection<?> names) || !names.contains(scope)) {
            throw new ScopeMissingException(scope);
        }
    }
}
