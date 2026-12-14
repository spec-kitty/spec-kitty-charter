package ai.speckitty.charter.packs.infra.api;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * The scope each operation of the contract requires (ADR-0087), judged from the method and the path alone, before the
 * request is routed and before anything is looked up. Every operation of the contract declares the same requirement as
 * its {@code security}; {@code OperationScopesContractTest} keeps the two equal.
 *
 * <ul>
 *   <li>{@code /}, {@code /info} and {@code /openapi.yaml}: no scope, any valid token;
 *   <li>a read of {@code /offering} or of {@code /packs}: {@code offering:read}; any other method there, and every
 *       method of {@code /pack-registrations}: {@code offering:publish};
 *   <li>a read under {@code /activations}: {@code activation:read}; the {@code PUT} of a selection or of a preset of an
 *       activation, which adds: {@code activation:modify}; any other write under {@code /activations}, the create, the
 *       replace and the delete of an activation, an unselect, a deactivate and a re-activate among them:
 *       {@code activation:compose} (B2-3: undoing an established selection or exclusion is composing).
 * </ul>
 *
 * A read is a {@code GET}, a {@code HEAD} or an {@code OPTIONS}. The path is judged as the router matches it: each
 * segment percent-decoded and its {@code ;} parameters cut, so an encoded spelling of a segment is the segment. Anything
 * else, a path outside the API base path, a segment the router would not take as written ({@code .}, {@code ..}, an
 * empty segment) or a first segment the contract does not have, requires every scope: only a token that holds them all
 * learns what the service answers there.
 */
public final class OperationScopes {

    private static final Set<String> READ_METHODS = Set.of("GET", "HEAD", "OPTIONS");
    private static final Set<String> UNSCOPED = Set.of("", "info", "openapi.yaml");
    private static final Set<String> MODIFY_RESOURCES = Set.of("selections", "presets");

    private final String basePath;

    /**
     * The scopes of the operations below a base path.
     *
     * @param basePath the API base path, for example {@code /api/v1}
     */
    public OperationScopes(String basePath) {
        this.basePath = basePath.endsWith("/") ? basePath.substring(0, basePath.length() - 1) : basePath;
    }

    /**
     * The scopes a request requires.
     *
     * @param method the HTTP method
     * @param requestUri the request URI as sent, undecoded, without its query
     * @param contextPath the servlet context path; empty when the service has none
     * @return the scopes; empty when any valid token may call it, every scope when the request is no operation of the
     *     contract
     */
    public Set<AccessScope> required(String method, String requestUri, String contextPath) {
        String uri = requestUri.startsWith(contextPath) ? requestUri.substring(contextPath.length()) : requestUri;
        if (!uri.equals(basePath) && !uri.startsWith(basePath + "/")) {
            return EnumSet.allOf(AccessScope.class);
        }
        if (uri.equals(basePath)) {
            // The bare base path is no operation, but the service answers it with a redirect to the root, so it is
            // as open as the root: any valid token reads it.
            return READ_METHODS.contains(method.toUpperCase(Locale.ROOT))
                    ? EnumSet.noneOf(AccessScope.class)
                    : EnumSet.allOf(AccessScope.class);
        }
        return segments(uri.substring(basePath.length()))
                .map(path -> forPath(method.toUpperCase(Locale.ROOT), path))
                .orElseGet(() -> EnumSet.allOf(AccessScope.class));
    }

    private static Set<AccessScope> forPath(String method, List<String> path) {
        boolean read = READ_METHODS.contains(method);
        String first = path.isEmpty() ? "" : path.getFirst();
        if (path.size() <= 1 && UNSCOPED.contains(first)) {
            return read ? EnumSet.noneOf(AccessScope.class) : EnumSet.allOf(AccessScope.class);
        }
        return switch (first) {
            case "offering", "packs" -> EnumSet.of(read ? AccessScope.OFFERING_READ : AccessScope.OFFERING_PUBLISH);
            case "pack-registrations" -> EnumSet.of(AccessScope.OFFERING_PUBLISH);
            case "activations" -> EnumSet.of(activationScope(method, read, path));
            default -> EnumSet.allOf(AccessScope.class);
        };
    }

    private static AccessScope activationScope(String method, boolean read, List<String> path) {
        if (read) {
            return AccessScope.ACTIVATION_READ;
        }
        return "PUT".equals(method) && path.size() >= 3 && MODIFY_RESOURCES.contains(path.get(2))
                ? AccessScope.ACTIVATION_MODIFY
                : AccessScope.ACTIVATION_COMPOSE;
    }

    /**
     * The decoded segments of a path below the base path; empty when a segment is one the router would not take as
     * written, or does not decode.
     */
    private static Optional<List<String>> segments(String path) {
        if (path.isEmpty()) {
            // Unreachable from required(), which answers the bare base path itself.
            return Optional.empty();
        }
        if (path.equals("/")) {
            return Optional.of(List.of());
        }
        List<String> segments = new ArrayList<>();
        for (String raw : path.substring(1).split("/", -1)) {
            int parameters = raw.indexOf(';');
            Optional<String> decoded = decode(parameters < 0 ? raw : raw.substring(0, parameters));
            if (decoded.isEmpty()
                    || decoded.get().isEmpty()
                    || decoded.get().equals(".")
                    || decoded.get().equals("..")) {
                return Optional.empty();
            }
            segments.add(decoded.get());
        }
        return Optional.of(segments);
    }

    /** Percent-decodes one segment as UTF-8; a {@code +} stays a {@code +}. Empty when an escape is malformed. */
    private static Optional<String> decode(String segment) {
        if (segment.indexOf('%') < 0) {
            return Optional.of(segment);
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream(segment.length());
        int i = 0;
        while (i < segment.length()) {
            if (segment.charAt(i) != '%') {
                int codePoint = segment.codePointAt(i);
                bytes.writeBytes(Character.toString(codePoint).getBytes(StandardCharsets.UTF_8));
                i += Character.charCount(codePoint);
                continue;
            }
            int high = i + 2 < segment.length() ? hexDigit(segment.charAt(i + 1)) : -1;
            int low = i + 2 < segment.length() ? hexDigit(segment.charAt(i + 2)) : -1;
            if (high < 0 || low < 0) {
                return Optional.empty();
            }
            bytes.write(high * 16 + low);
            i += 3;
        }
        return Optional.of(bytes.toString(StandardCharsets.UTF_8));
    }

    /** The value of an ASCII hex digit, {@code [0-9A-Fa-f]}; -1 for any other character, a non-ASCII digit included. */
    private static int hexDigit(char c) {
        if (c >= '0' && c <= '9') {
            return c - '0';
        }
        if (c >= 'a' && c <= 'f') {
            return c - 'a' + 10;
        }
        return c >= 'A' && c <= 'F' ? c - 'A' + 10 : -1;
    }
}
