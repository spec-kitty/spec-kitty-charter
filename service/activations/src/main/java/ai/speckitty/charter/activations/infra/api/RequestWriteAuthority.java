package ai.speckitty.charter.activations.infra.api;

import ai.speckitty.charter.activations.application.ActivationWrites;
import ai.speckitty.charter.activations.application.WriteAuthority;
import ai.speckitty.charter.web.ScopeRefusals;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

/**
 * The {@link WriteAuthority} of the request being served: whether the token the guard accepted holds
 * {@code activation:compose} ({@link ScopeRefusals#holds}). A thread that serves no request holds no scope, so its
 * writes are judged by their effect.
 */
@Component
public class RequestWriteAuthority implements WriteAuthority {

    /** The scope of A2, composition and establishment (ADR-0087). */
    static final String COMPOSE_SCOPE = ActivationWrites.COMPOSE_SCOPE;

    /** For Spring, which makes the adapter a bean. */
    public RequestWriteAuthority() {}

    @Override
    public boolean composes() {
        RequestAttributes request = RequestContextHolder.getRequestAttributes();
        return request != null && ScopeRefusals.holds(request, COMPOSE_SCOPE);
    }
}
