package ai.speckitty.charter.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.speckitty.charter.api.model.Problem;
import ai.speckitty.charter.kernel.transport.ScopeMissingException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * The scope a request's body adds (ADR-0087 amendment of 2026-12-13): held only when the guard recorded it for the
 * token, and refused with the guard's own answer otherwise.
 */
class ScopeRefusalsTest {

    private static ServletRequestAttributes holding(List<String> scopes) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(ScopeRefusals.HELD_ATTRIBUTE, scopes);
        return new ServletRequestAttributes(request);
    }

    @Test
    void aTokenHoldingTheScopePasses() {
        assertThatCode(() -> ScopeRefusals.require(
                        holding(List.of("activation:modify", "activation:compose")), "activation:compose"))
                .doesNotThrowAnyException();
    }

    @Test
    void aTokenWithoutTheScopeIsRefusedNamingIt() {
        assertThatThrownBy(() -> ScopeRefusals.require(holding(List.of("activation:modify")), "activation:compose"))
                .isInstanceOfSatisfying(
                        ScopeMissingException.class,
                        missing -> assertThat(missing.scopes()).isEqualTo("activation:compose"));
    }

    @Test
    void aRequestTheGuardRecordedNoScopesForHoldsNone() {
        ServletRequestAttributes unrecorded = new ServletRequestAttributes(new MockHttpServletRequest());

        assertThatThrownBy(() -> ScopeRefusals.require(unrecorded, "activation:compose"))
                .isInstanceOf(ScopeMissingException.class);
    }

    @Test
    void theRefusalIsTheGuardsAnswer() {
        ResponseEntity<Problem> answer =
                new RefusalHandler().scopeMissing(new ScopeMissingException("activation:compose"));

        assertThat(answer.getStatusCode().value()).isEqualTo(403);
        assertThat(answer.getHeaders().getFirst(HttpHeaders.WWW_AUTHENTICATE))
                .isEqualTo("Bearer error=\"insufficient_scope\", scope=\"activation:compose\"");
        assertThat(answer.getBody()).isNotNull();
        assertThat(answer.getBody().getCode()).isEqualTo("scope_missing");
        assertThat(answer.getBody().getDetail()).contains("activation:compose");
    }

    @Test
    void aRefusalWithAReasonStatesItAfterTheScope() {
        ResponseEntity<Problem> answer = new RefusalHandler()
                .scopeMissing(new ScopeMissingException("activation:compose", "It would override directive:T."));

        assertThat(answer.getHeaders().getFirst(HttpHeaders.WWW_AUTHENTICATE))
                .isEqualTo("Bearer error=\"insufficient_scope\", scope=\"activation:compose\"");
        assertThat(answer.getBody()).isNotNull();
        assertThat(answer.getBody().getDetail())
                .isEqualTo("The token does not hold the scope this operation requires: activation:compose."
                        + " It would override directive:T.");
    }

    @Test
    void holdsAnswersWhetherTheGuardRecordedTheScope() {
        assertThat(ScopeRefusals.holds(holding(List.of("activation:compose")), "activation:compose"))
                .isTrue();
        assertThat(ScopeRefusals.holds(holding(List.of("activation:modify")), "activation:compose"))
                .isFalse();
        assertThat(ScopeRefusals.holds(
                        new ServletRequestAttributes(new MockHttpServletRequest()), "activation:compose"))
                .isFalse();
    }
}
