package ai.speckitty.charter.packs.infra.api;

import ai.speckitty.charter.api.model.Problem;
import ai.speckitty.charter.kernel.transport.HeaderNames;
import ai.speckitty.charter.packs.application.AuditLog;
import ai.speckitty.charter.packs.application.ServiceInfoQuery;
import ai.speckitty.charter.web.Problems;
import ai.speckitty.charter.web.ScopeRefusals;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

/**
 * The gate in front of every operation (ADR-0011, D9; ADR-0087): the service answers the holders of the tokens it is
 * configured with, each within the scopes its token holds, and never a browser. In this order:
 *
 * <ol>
 *   <li>a host name its {@link GuardPolicy} does not accept is a 403: the server name and every {@code Host} value
 *       must be accepted, and under a configured list a request without {@code Host} is refused too. Under the
 *       loopback policy (ADR-0018 D9) the names are {@code localhost}, {@code 127.0.0.1} and {@code [::1]}; a
 *       containerized service is given its configured list (ADR-0041 D6). This is what stops DNS rebinding, because
 *       a same-origin {@code GET} carries no {@code Origin}. Only the name is judged, never the port;
 *   <li>an {@code Origin}, {@code Sec-Fetch-Site} or {@code Sec-Fetch-Mode} header is a 403;
 *   <li>a {@code GET} of a path the policy exempts passes without the token: the health check of ADR-0041 D7,
 *       when the deployable configures one;
 *   <li>when no token is configured (possible only with the development flag, see {@code GuardWiring}) the request
 *       passes;
 *   <li>a missing, malformed or wrong {@code Authorization: Bearer} credential is a 401 that names the scheme in
 *       {@code WWW-Authenticate};
 *   <li>a token that lacks a scope the operation requires ({@link OperationScopes}) is a 403 {@code scope_missing}
 *       whose {@code WWW-Authenticate} names the scope (RFC 6750, section 3.1). The method and the path decide the
 *       scope, so the refusal comes before anything is looked up, and a refused token learns nothing about whether a
 *       pack or an activation exists.
 * </ol>
 *
 * The browser checks come first and are always on, so a browser is not told whether a token would have been
 * accepted. A refusal is answered here: the filter writes the contract-version and worktree headers and the
 * {@code Problem} body itself, never calls the chain, reads no pack file and sets no {@code Charter-Source-Fingerprint}.
 * It is registered at the highest precedence for every request dispatch, so an unknown path is a 401 before it is a
 * 404.
 *
 * <p>What it does not cover is what the servlet container answers before any filter runs: a malformed request the
 * connector rejects (a bad path encoding, an oversized header, a missing {@code Host}) is a 400 {@code Problem}
 * ({@link ProblemErrorReportValve}) that carries no Charter header. The contract says so.
 *
 * <p>A request it passes carries the scopes of its token in the request attribute {@link ScopeRefusals#HELD_ATTRIBUTE}
 * (every scope under the development flag), for the one check a body adds: an {@code applyActivationPreset} with
 * {@code replace: true} also needs {@code activation:compose} (ADR-0087 amendment of 2026-12-13), refused as this guard
 * refuses a scope.
 *
 * <p>A token is never logged, echoed or put in a header; the audit log names it by its configured name.
 */
public class WorktreeGuard extends OncePerRequestFilter {

    private static final List<String> BROWSER_HEADERS = List.of("Origin", "Sec-Fetch-Site", "Sec-Fetch-Mode");
    private static final String BEARER = "Bearer";
    private static final String BEARER_PREFIX = BEARER + " ";
    /** What the development flag holds: every scope, recorded for the checks a request's body adds. */
    private static final List<String> EVERY_SCOPE =
            Arrays.stream(AccessScope.values()).map(AccessScope::wire).toList();

    private final @Nullable AccessTokens tokens;
    private final GuardPolicy policy;
    private final ServiceInfoQuery info;
    private final Supplier<ObjectMapper> mapper;
    private final AuditLog audit;
    private final RegistrationPaths paths;
    private final OperationScopes scopes;

    /**
     * A guard for the worktree {@code info} names.
     *
     * @param tokens the tokens the service accepts, or {@code null} to enforce none (the development flag); the
     *     browser checks stay on
     * @param info the use case that knows the worktree id; its pack files are never read here
     * @param mapper the application's JSON mapper, resolved when a refusal is first written, so the problem bodies
     *     serialize as every other problem body does
     */
    public WorktreeGuard(@Nullable AccessTokens tokens, ServiceInfoQuery info, Supplier<ObjectMapper> mapper) {
        this(tokens, GuardPolicy.loopback(), info, mapper);
    }

    /**
     * A guard for the worktree {@code info} names, judging host names and token-exempt paths by {@code policy}.
     *
     * @param tokens the tokens the service accepts, or {@code null} to enforce none (the development flag); the
     *     browser checks stay on
     * @param policy the host names accepted and the paths a {@code GET} may reach without the token
     * @param info the use case that knows the worktree id; its pack files are never read here
     * @param mapper the application's JSON mapper, resolved when a refusal is first written, so the problem bodies
     *     serialize as every other problem body does
     */
    public WorktreeGuard(
            @Nullable AccessTokens tokens, GuardPolicy policy, ServiceInfoQuery info, Supplier<ObjectMapper> mapper) {
        this(tokens, policy, info, mapper, entry -> {}, "/api/v1");
    }

    /**
     * A guard that also writes the audit entry of a registration or {@code DELETE} attempt it refuses (NFR-010, decision
     * DM-01M6TR1KDAJ64GMJD6AYNZKT59): a {@code 401} or {@code 403} is answered here, before the controller, so the guard
     * is the only place that can enter it.
     *
     * @param tokens the tokens the service accepts, or {@code null} to enforce none (the development flag)
     * @param policy the host names accepted and the paths a {@code GET} may reach without the token
     * @param info the use case that knows the worktree id
     * @param mapper the application's JSON mapper
     * @param audit the audit log
     * @param basePath the API base path, which tells a registration path and an operation's scope from any other
     */
    public WorktreeGuard(
            @Nullable AccessTokens tokens,
            GuardPolicy policy,
            ServiceInfoQuery info,
            Supplier<ObjectMapper> mapper,
            AuditLog audit,
            String basePath) {
        this.tokens = tokens;
        this.policy = policy;
        this.info = info;
        this.mapper = mapper;
        this.audit = audit;
        this.paths = new RegistrationPaths(basePath);
        this.scopes = new OperationScopes(basePath);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (!fromAcceptedName(request) || sentByBrowser(request)) {
            auditRefusal(request, HttpStatus.FORBIDDEN, rejectedOrNone(request));
            refuse(response, HttpStatus.FORBIDDEN);
            return;
        }
        if (tokens == null || policy.exemptsFromToken(request)) {
            request.setAttribute(AuditContext.CREDENTIAL_ATTRIBUTE, AuditLog.Credential.NONE);
            if (tokens == null) {
                request.setAttribute(ScopeRefusals.HELD_ATTRIBUTE, EVERY_SCOPE);
            }
            chain.doFilter(request, response);
            return;
        }
        Optional<AccessToken> holder = presentedToken(request, tokens);
        if (holder.isEmpty()) {
            auditRefusal(request, HttpStatus.UNAUTHORIZED, rejectedOrNone(request));
            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, BEARER);
            refuse(response, HttpStatus.UNAUTHORIZED);
            return;
        }
        AccessToken token = holder.get();
        AuditLog.Credential credential = AuditLog.Credential.token(token.name(), token.scopeNames());
        Set<AccessScope> required =
                scopes.required(request.getMethod(), request.getRequestURI(), request.getContextPath());
        if (!token.holdsAll(required)) {
            auditRefusal(request, HttpStatus.FORBIDDEN, credential);
            refuseScope(response, required);
            return;
        }
        request.setAttribute(AuditContext.CREDENTIAL_ATTRIBUTE, credential);
        request.setAttribute(ScopeRefusals.HELD_ATTRIBUTE, List.copyOf(token.scopeNames()));
        chain.doFilter(request, response);
    }

    /** {@code rejected} when the request presented any credential, {@code none} when it presented none. */
    private static AuditLog.Credential rejectedOrNone(HttpServletRequest request) {
        return request.getHeaders(HttpHeaders.AUTHORIZATION).hasMoreElements()
                ? AuditLog.Credential.REJECTED
                : AuditLog.Credential.NONE;
    }

    /** The entry of a registration or DELETE attempt the guard refuses: the controller never sees it. */
    private void auditRefusal(HttpServletRequest request, HttpStatus status, AuditLog.Credential credential) {
        paths.classify(request.getMethod(), request.getRequestURI())
                .ifPresent(attempt -> audit.record(new AuditLog.Entry(
                        Instant.now(),
                        info.worktree(),
                        credential,
                        attempt.operation(),
                        attempt.packId(),
                        attempt.sourceKind(),
                        "",
                        "refused:" + status.value(),
                        "",
                        "")));
    }

    private static boolean sentByBrowser(HttpServletRequest request) {
        for (String header : BROWSER_HEADERS) {
            if (request.getHeaders(header).hasMoreElements()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Every name the request gives for the host, the server name and each {@code Host} header, must be accepted; under
     * a configured list there must be a {@code Host} header at all.
     */
    private boolean fromAcceptedName(HttpServletRequest request) {
        String serverName = request.getServerName();
        if (serverName == null || !isAccepted(serverName)) {
            return false;
        }
        List<String> hosts = Collections.list(request.getHeaders(HttpHeaders.HOST));
        if (hosts.isEmpty() && policy.hostHeaderRequired()) {
            return false;
        }
        return hosts.stream().allMatch(this::isAccepted);
    }

    private boolean isAccepted(String hostValue) {
        return policy.acceptsHost(hostName(hostValue.strip()));
    }

    /**
     * The name of a {@code Host} value without its port. A value that is not {@code name}, {@code name:digits},
     * {@code [ipv6]} or {@code [ipv6]:digits} is returned whole, so that it names no loopback host.
     */
    private static String hostName(String value) {
        if (value.startsWith("[")) {
            int end = value.indexOf(']');
            return end > 0 && isPortSuffix(value.substring(end + 1)) ? value.substring(0, end + 1) : value;
        }
        int colon = value.indexOf(':');
        if (colon < 0 || colon != value.lastIndexOf(':')) {
            return value;
        }
        return isPortSuffix(value.substring(colon)) ? value.substring(0, colon) : value;
    }

    private static boolean isPortSuffix(String rest) {
        return rest.isEmpty() || rest.matches(":\\d*");
    }

    /** The token of a single {@code Authorization: Bearer <token>} header, the scheme matched without regard to case. */
    private static Optional<AccessToken> presentedToken(HttpServletRequest request, AccessTokens accepted) {
        List<String> values = Collections.list(request.getHeaders(HttpHeaders.AUTHORIZATION));
        if (values.size() != 1) {
            return Optional.empty();
        }
        String value = values.getFirst();
        return value.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())
                ? accepted.match(value.substring(BEARER_PREFIX.length()))
                : Optional.empty();
    }

    /**
     * The 403 of a token that lacks a scope: a {@code CharterRefusal} with the code {@code scope_missing}, and the
     * challenge of RFC 6750, section 3.1, naming every scope the operation requires.
     */
    private void refuseScope(HttpServletResponse response, Set<AccessScope> required) throws IOException {
        String names = EnumSet.copyOf(required).stream().map(AccessScope::wire).collect(Collectors.joining(" "));
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, ScopeRefusals.challenge(names));
        write(response, HttpStatus.FORBIDDEN, ScopeRefusals.problem(names));
    }

    private void refuse(HttpServletResponse response, HttpStatus status) throws IOException {
        write(response, status, new Problem(Problems.title(status), status.value()));
    }

    private void write(HttpServletResponse response, HttpStatus status, Problem problem) throws IOException {
        byte[] body = mapper.get().writeValueAsBytes(problem);
        response.setStatus(status.value());
        response.setHeader(HeaderNames.CONTRACT_VERSION, ContractVersion.value());
        response.setHeader(CharterHeaders.WORKTREE, info.worktree());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setContentLength(body.length);
        response.getOutputStream().write(body);
        response.flushBuffer();
    }
}
