package ai.speckitty.charter.deployable;

import static ai.speckitty.charter.testfixtures.TokenDigests.entry;
import static ai.speckitty.charter.testfixtures.TokenDigests.sha256Hex;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import ai.speckitty.charter.kernel.config.StartupRefusal;
import ai.speckitty.charter.packs.infra.api.AccessScope;
import ai.speckitty.charter.packs.infra.api.AccessToken;
import ai.speckitty.charter.packs.infra.api.AccessTokens;
import java.util.EnumSet;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** The format of {@code charter.scoped-tokens} and the starts it refuses (ADR-0087, scenario 11). */
class ScopedTokenListTest {

    private static final String LOCAL = "0123456789abcdef0123456789abcdef0123";
    private static final String CONSUMER = "consumer-consumer-consumer-consumer-0123";
    private static final String PUBLISHER = "publisher-publisher-publisher-publisher-01";

    private final AccessToken local = AccessTokens.localToken(LOCAL);

    private static String refusalOf(String list) {
        AccessToken local = AccessTokens.localToken(LOCAL);
        StartupRefusal refusal = catchThrowableOfType(StartupRefusal.class, () -> ScopedTokenList.parse(local, list));
        assertThat(refusal).as("the start is refused").isNotNull();
        return refusal.getMessage();
    }

    @Test
    void anEmptyListLeavesTheLocalTokenAlone() {
        AccessTokens tokens = ScopedTokenList.parse(local, "");

        assertThat(tokens.tokens()).containsExactly(local);
    }

    @Test
    void eachEntryIsATokenWithItsNameAndScopes() {
        AccessTokens tokens = ScopedTokenList.parse(
                local,
                entry("consumer", CONSUMER, "offering:read activation:read") + "\n"
                        + entry("publisher", PUBLISHER, "offering:read offering:publish"));

        assertThat(tokens.match(CONSUMER)).hasValueSatisfying(token -> {
            assertThat(token.name()).isEqualTo("consumer");
            assertThat(token.scopes()).isEqualTo(EnumSet.of(AccessScope.OFFERING_READ, AccessScope.ACTIVATION_READ));
        });
        assertThat(tokens.match(PUBLISHER))
                .hasValueSatisfying(token -> assertThat(token.scopes())
                        .isEqualTo(EnumSet.of(AccessScope.OFFERING_READ, AccessScope.OFFERING_PUBLISH)));
        assertThat(tokens.match(LOCAL)).containsSame(local);
    }

    @Test
    void entriesMayBeSeparatedBySemicolonsAndCarryCommentsBlankLinesAndExtraWhitespace() {
        AccessTokens tokens = ScopedTokenList.parse(
                local,
                "# the agents\n\n  " + entry("consumer", CONSUMER, "offering:read") + "  ;\t"
                        + entry("publisher", PUBLISHER, "offering:publish   offering:read") + ";\r\n");

        assertThat(tokens.tokens())
                .extracting(AccessToken::name)
                .containsExactly("charter-token", "consumer", "publisher");
    }

    @Test
    void aRepeatedScopeIsHeldOnce() {
        AccessTokens tokens = ScopedTokenList.parse(local, entry("consumer", CONSUMER, "offering:read offering:read"));

        assertThat(tokens.match(CONSUMER).orElseThrow().scopeNames()).containsExactly("offering:read");
    }

    @Test
    void anEntryWithNoScopeIsRefused() {
        assertThat(refusalOf("consumer sha256:" + sha256Hex(CONSUMER)))
                .isEqualTo(
                        "charter.scoped-tokens: entry 1 (consumer) is refused: it holds no scope; name at least one"
                                + " of offering:read, offering:publish, activation:read, activation:compose, activation:modify");
    }

    @ParameterizedTest
    @ValueSource(
            strings = {"offering:write", "activation:write", "OFFERING:READ", "admin", "offering:read,activation:read"})
    void anUnknownScopeIsRefusedByName(String scope) {
        assertThat(refusalOf(entry("consumer", CONSUMER, scope)))
                .startsWith("charter.scoped-tokens: entry 1 (consumer) is refused: the scope " + scope + " is unknown");
    }

    @Test
    void twoEntriesWithOneDigestAreRefused() {
        String list = entry("consumer", CONSUMER, "offering:read") + "\n" + entry("twin", CONSUMER, "activation:read");

        assertThat(refusalOf(list))
                .isEqualTo("charter.scoped-tokens: entry 2 (twin) is refused: its digest is the digest of the entry"
                        + " named consumer; every token must be a token of its own");
    }

    @Test
    void anEntryWithTheDigestOfTheLocalTokenIsRefused() {
        assertThat(refusalOf(entry("again", LOCAL, "offering:read")))
                .isEqualTo("charter.scoped-tokens: entry 1 (again) is refused: its digest is the digest of"
                        + " charter.token; every token must be a token of its own");
    }

    @Test
    void twoEntriesWithOneNameAreRefused() {
        String list =
                entry("consumer", CONSUMER, "offering:read") + ";" + entry("consumer", PUBLISHER, "offering:read");

        assertThat(refusalOf(list))
                .isEqualTo(
                        "charter.scoped-tokens: entry 2 (consumer) is refused: another entry is" + " named consumer");
    }

    @Test
    void theLocalTokensNameCannotBeTaken() {
        assertThat(refusalOf(entry("charter-token", CONSUMER, "offering:read")))
                .isEqualTo("charter.scoped-tokens: entry 1 (charter-token) is refused: the name charter-token is the"
                        + " local token's (charter.token)");
    }

    @ParameterizedTest
    @CsvSource({
        "'Consumer', name",
        "'-consumer', name",
        "'consumer', no digest",
        "'consumer " + "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef offering:read', second field",
        "'consumer sha256:0123 offering:read', second field",
        "'consumer sha256:0123456789ABCDEF0123456789abcdef0123456789abcdef0123456789abcdef offering:read', second field"
    })
    void aMalformedEntryIsRefused(String list, String reason) {
        assertThat(refusalOf(list)).startsWith("charter.scoped-tokens: entry 1").contains(reason);
    }

    @Test
    void aTokenInPlaceOfItsDigestIsRefusedAndNeverEchoed() {
        String message = refusalOf("consumer " + CONSUMER + " offering:read");

        assertThat(message).contains("never a token").doesNotContain(CONSUMER);
    }

    @Test
    void aRefusalNeverNamesADigest() {
        String list = entry("consumer", CONSUMER, "offering:read") + "\n" + entry("twin", CONSUMER, "activation:read");

        assertThat(refusalOf(list)).doesNotContain(sha256Hex(CONSUMER));
    }
}
