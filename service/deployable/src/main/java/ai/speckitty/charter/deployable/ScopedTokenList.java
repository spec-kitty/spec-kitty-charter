package ai.speckitty.charter.deployable;

import ai.speckitty.charter.kernel.config.StartupRefusal;
import ai.speckitty.charter.packs.infra.api.AccessScope;
import ai.speckitty.charter.packs.infra.api.AccessToken;
import ai.speckitty.charter.packs.infra.api.AccessTokens;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Reads {@code charter.scoped-tokens}, the scoped tokens a deployer configures beside {@code charter.token}
 * (ADR-0087). The value holds one entry per line, or per {@code ;}; a blank entry and a line that starts with {@code #}
 * are skipped. An entry is three or more fields separated by whitespace:
 *
 * <pre>{@code
 * <name> sha256:<64 lowercase hex digits> <scope> [<scope> ...]
 * }</pre>
 *
 * <ul>
 *   <li>the name is what the audit log calls the token: a lowercase letter or digit, then up to 63 lowercase letters,
 *       digits, dots, dashes or underscores. {@value AccessTokens#LOCAL_TOKEN_NAME} is the local token's and cannot be
 *       taken;
 *   <li>the digest is the SHA-256 of the token's UTF-8 bytes, never the token: a digest is no secret, so the list may
 *       come from any source, the command line included, while the token itself is held by its client alone;
 *   <li>the scopes are the contract's role names: {@code offering:read}, {@code offering:publish},
 *       {@code activation:read}, {@code activation:compose} and {@code activation:modify}.
 * </ul>
 *
 * The start is refused, naming the entry by its position and its name and never by its digest, for an entry that is
 * malformed, has no scope, names a scope the service does not know, takes a name another entry has, or has the digest of
 * another entry or of {@code charter.token}.
 */
final class ScopedTokenList {

    /** The property that holds the list. */
    static final String PROPERTY = "charter.scoped-tokens";

    private static final String DIGEST_PREFIX = "sha256:";
    private static final Pattern NAME = Pattern.compile("[a-z0-9][a-z0-9._-]{0,63}");
    private static final Pattern DIGEST = Pattern.compile("[0-9a-f]{64}");
    private static final Pattern ENTRY_SEPARATOR = Pattern.compile("[;\\r\\n]+");
    private static final Pattern FIELD_SEPARATOR = Pattern.compile("\\s+");

    private ScopedTokenList() {}

    /**
     * The tokens the service accepts: {@code local} first, then each entry of {@code list}.
     *
     * @param local the token of {@code charter.token}, which holds every scope
     * @param list the value of {@code charter.scoped-tokens}; blank when none is configured
     * @return the tokens
     * @throws StartupRefusal when an entry breaks a rule above; the message names the entry, never a digest
     */
    static AccessTokens parse(AccessToken local, String list) {
        List<AccessToken> tokens = new ArrayList<>();
        tokens.add(local);
        int position = 0;
        for (String raw : ENTRY_SEPARATOR.splitAsStream(list).toList()) {
            String entry = raw.strip();
            if (entry.isEmpty() || entry.startsWith("#")) {
                continue;
            }
            position++;
            AccessToken token = entry(position, entry);
            refuseDuplicate(position, token, tokens);
            tokens.add(token);
        }
        return AccessTokens.of(tokens);
    }

    private static AccessToken entry(int position, String entry) {
        List<String> fields = FIELD_SEPARATOR.splitAsStream(entry).toList();
        String name = fields.getFirst();
        if (!NAME.matcher(name).matches()) {
            throw refusal(
                    position,
                    "its name must be a lowercase letter or digit followed by up to 63 lowercase"
                            + " letters, digits, dots, dashes or underscores");
        }
        if (AccessTokens.LOCAL_TOKEN_NAME.equals(name)) {
            throw refusal(position, name, "the name " + name + " is the local token's (charter.token)");
        }
        if (fields.size() < 2) {
            throw refusal(position, name, "it has no digest; write <name> sha256:<hex> <scope> [<scope> ...]");
        }
        byte[] digest = digest(position, name, fields.get(1));
        if (fields.size() < 3) {
            throw refusal(position, name, "it holds no scope; name at least one of " + knownScopes());
        }
        return AccessToken.ofDigest(name, digest, scopes(position, name, fields.subList(2, fields.size())));
    }

    private static byte[] digest(int position, String name, String field) {
        if (!field.startsWith(DIGEST_PREFIX)
                || !DIGEST.matcher(field.substring(DIGEST_PREFIX.length())).matches()) {
            throw refusal(
                    position,
                    name,
                    "its second field must be sha256: and the 64 lowercase hex digits of the"
                            + " token's SHA-256 digest; the list holds digests, never a token");
        }
        return HexFormat.of().parseHex(field.substring(DIGEST_PREFIX.length()));
    }

    private static Set<AccessScope> scopes(int position, String name, List<String> fields) {
        Set<AccessScope> scopes = EnumSet.noneOf(AccessScope.class);
        for (String field : fields) {
            Optional<AccessScope> scope = AccessScope.named(field);
            if (scope.isEmpty()) {
                throw refusal(position, name, "the scope " + field + " is unknown; the scopes are " + knownScopes());
            }
            scopes.add(scope.get());
        }
        return scopes;
    }

    private static void refuseDuplicate(int position, AccessToken token, List<AccessToken> earlier) {
        for (AccessToken other : earlier) {
            if (other.name().equals(token.name())) {
                throw refusal(position, token.name(), "another entry is named " + token.name());
            }
            if (other.sameDigestAs(token)) {
                throw refusal(
                        position,
                        token.name(),
                        "its digest is the digest of " + describe(other) + "; every token must be a token of its own");
            }
        }
    }

    private static String describe(AccessToken token) {
        return AccessTokens.LOCAL_TOKEN_NAME.equals(token.name()) ? "charter.token" : "the entry named " + token.name();
    }

    private static String knownScopes() {
        return Arrays.stream(AccessScope.values()).map(AccessScope::wire).collect(Collectors.joining(", "));
    }

    private static StartupRefusal refusal(int position, String reason) {
        return new StartupRefusal(PROPERTY + ": entry " + position + " is refused: " + reason);
    }

    private static StartupRefusal refusal(int position, String name, String reason) {
        return new StartupRefusal(PROPERTY + ": entry " + position + " (" + name + ") is refused: " + reason);
    }
}
