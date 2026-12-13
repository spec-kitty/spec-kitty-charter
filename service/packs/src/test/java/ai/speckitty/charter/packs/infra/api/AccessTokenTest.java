package ai.speckitty.charter.packs.infra.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.EnumSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AccessTokenTest {

    private static final String TOKEN = "0123456789abcdef0123456789abcdef0123";

    private final AccessToken token = AccessToken.ofSecret("consumer", TOKEN, Set.of(AccessScope.OFFERING_READ));

    @Test
    void theTokenItWasMadeFromMatches() {
        assertThat(token.matches(TOKEN)).isTrue();
    }

    @Test
    void aTokenOfTheSameLengthThatDiffersInOneCharacterDoesNotMatch() {
        assertThat(token.matches("0123456789abcdef0123456789abcdef0124")).isFalse();
    }

    @Test
    void aTokenThatDiffersOnlyInCaseDoesNotMatch() {
        assertThat(token.matches(TOKEN.replace('a', 'A'))).isFalse();
    }

    @ParameterizedTest
    @ValueSource(
            strings = {"", " ", "0", "0123456789abcdef0123456789abcdef012", "0123456789abcdef0123456789abcdef01234"})
    void aTokenOfAnotherLengthDoesNotMatch(String presented) {
        assertThat(token.matches(presented)).isFalse();
    }

    @Test
    void aTokenWithTheRightPrefixOrSuffixOnlyDoesNotMatch() {
        assertThat(token.matches(TOKEN + TOKEN)).isFalse();
        assertThat(token.matches(TOKEN + " ")).isFalse();
        assertThat(token.matches(" " + TOKEN)).isFalse();
    }

    @Test
    void noCredentialDoesNotMatch() {
        assertThat(token.matches(null)).isFalse();
    }

    @Test
    void twoHoldersOfDifferentTokensDoNotMatchEachOthersToken() {
        AccessToken other = AccessToken.ofSecret(
                "other", "another-token-another-token-another-token", Set.of(AccessScope.OFFERING_READ));
        assertThat(other.matches(TOKEN)).isFalse();
        assertThat(other.matches("another-token-another-token-another-token")).isTrue();
    }

    @Test
    void aMultiByteTokenMatchesByItsUtf8Bytes() {
        String unicode = "tökén-tökén-tökén-tökén-tökén-tökén";
        AccessToken holder = AccessToken.ofSecret("unicode", unicode, Set.of(AccessScope.OFFERING_READ));
        assertThat(holder.matches(unicode)).isTrue();
        assertThat(holder.matches(unicode.replace('ö', 'o'))).isFalse();
    }

    @Test
    void itPrintsItsNameAndScopesAndNeverTheTokenNorItsDigest() {
        assertThat(token).hasToString("AccessToken[consumer, [offering:read]]");
        assertThat(String.valueOf(token)).doesNotContain(HexFormat.of().formatHex(AccessToken.sha256(TOKEN)));
        assertThat(String.valueOf(token)).doesNotContain(TOKEN);
        assertThat(String.format("%s %s", token, token)).doesNotContain(TOKEN);
    }

    @Test
    void itHoldsNoFieldThatIsTheTokenText() {
        for (java.lang.reflect.Field field : AccessToken.class.getDeclaredFields()) {
            assertThat(field.getType()).as(field.getName()).isNotEqualTo(char[].class);
            if (field.getType() == String.class) {
                assertThat(field.getName())
                        .as("the one text a token holds is its name")
                        .isEqualTo("name");
            }
        }
    }

    @Test
    void aDigestTheConfigurationGivesMatchesTheTokenItIsTheDigestOf() {
        AccessToken configured =
                AccessToken.ofDigest("consumer", AccessToken.sha256(TOKEN), Set.of(AccessScope.ACTIVATION_READ));
        assertThat(configured.matches(TOKEN)).isTrue();
        assertThat(configured.sameDigestAs(token)).isTrue();
        assertThat(configured.matches(HexFormat.of().formatHex(AccessToken.sha256(TOKEN))))
                .isFalse();
    }

    @Test
    void aTokenWithoutAScopeOrWithAShortDigestIsRefused() {
        assertThatThrownBy(() -> AccessToken.ofSecret("none", TOKEN, Set.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("none holds no scope");
        assertThatThrownBy(() -> AccessToken.ofDigest("short", new byte[31], Set.of(AccessScope.OFFERING_READ)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void itHoldsTheScopesItWasGivenAndNoOther() {
        AccessToken publisher = AccessToken.ofSecret(
                "publisher", TOKEN, List.of(AccessScope.OFFERING_PUBLISH, AccessScope.OFFERING_READ));
        assertThat(publisher.scopeNames()).containsExactly("offering:read", "offering:publish");
        assertThat(publisher.holdsAll(Set.of())).isTrue();
        assertThat(publisher.holdsAll(Set.of(AccessScope.OFFERING_PUBLISH))).isTrue();
        assertThat(publisher.holdsAll(EnumSet.of(AccessScope.OFFERING_PUBLISH, AccessScope.ACTIVATION_READ)))
                .isFalse();
    }
}
