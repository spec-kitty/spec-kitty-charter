package ai.speckitty.charter.packs.infra.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class AccessTokensTest {

    private static final String LOCAL = "0123456789abcdef0123456789abcdef0123";
    private static final String CONSUMER = "consumer-consumer-consumer-consumer-0123";

    @Test
    void theLocalTokenHoldsEveryScopeUnderItsReservedName() {
        AccessTokens tokens = AccessTokens.local(LOCAL);

        assertThat(tokens.match(LOCAL)).hasValueSatisfying(token -> {
            assertThat(token.name()).isEqualTo(AccessTokens.LOCAL_TOKEN_NAME);
            assertThat(token.scopes()).isEqualTo(EnumSet.allOf(AccessScope.class));
        });
    }

    @Test
    void aCredentialMatchesTheOneTokenItIsAndNoOther() {
        AccessToken consumer = AccessToken.ofSecret("consumer", CONSUMER, Set.of(AccessScope.OFFERING_READ));
        AccessTokens tokens = AccessTokens.of(List.of(AccessTokens.localToken(LOCAL), consumer));

        assertThat(tokens.match(CONSUMER)).containsSame(consumer);
        assertThat(tokens.match(LOCAL))
                .hasValueSatisfying(token -> assertThat(token.name()).isEqualTo("charter-token"));
        assertThat(tokens.match("an-unknown-token-an-unknown-token-01234")).isEmpty();
        assertThat(tokens.match(null)).isEmpty();
    }

    @Test
    void twoTokensWithOneDigestAreRefused() {
        AccessToken twin = AccessToken.ofSecret("twin", LOCAL, Set.of(AccessScope.OFFERING_READ));

        assertThatThrownBy(() -> AccessTokens.of(List.of(AccessTokens.localToken(LOCAL), twin)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("the tokens charter-token and twin are the same token");
    }

    @Test
    void twoTokensWithOneNameAreRefused() {
        AccessToken first = AccessToken.ofSecret("same", CONSUMER, Set.of(AccessScope.OFFERING_READ));
        AccessToken second = AccessToken.ofSecret("same", LOCAL, Set.of(AccessScope.OFFERING_READ));

        assertThatThrownBy(() -> AccessTokens.of(List.of(first, second)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("two tokens are named same");
    }

    @Test
    void anEmptyListIsRefusedAndTheSetPrintsNoDigest() {
        assertThatThrownBy(() -> AccessTokens.of(List.of())).isInstanceOf(IllegalArgumentException.class);
        assertThat(AccessTokens.local(LOCAL).toString()).doesNotContain(LOCAL).contains("charter-token");
    }
}
