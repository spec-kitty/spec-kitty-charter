package ai.speckitty.charter.web;

import ai.speckitty.charter.kernel.domain.RefusalViolation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.ElementKind;
import jakarta.validation.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.TypeMismatchException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.util.UrlPathHelper;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.MismatchedInputException;
import tools.jackson.databind.exc.UnrecognizedPropertyException;

/**
 * Answers every failure that is not a charter refusal with a closed {@code Problem} body: the Spring MVC
 * exceptions (an unknown path, a representation the request does not accept, a method the path does not have)
 * with their own status, anything else with the 500 {@code internal_error} refusal. {@link RefusalHandler} answers the refusals; it runs first.
 */
@RestControllerAdvice
@Order(Ordered.LOWEST_PRECEDENCE)
public class ProblemHandler extends ResponseEntityExceptionHandler {

    private static final UrlPathHelper PATHS = new UrlPathHelper();

    private final String basePath;

    /** The handler of a service whose API is under {@code /api/v1}. */
    public ProblemHandler() {
        this("/api/v1");
    }

    /**
     * For Spring, which finds the advice by component scan.
     *
     * @param basePath the server prefix of the API, for example {@code /api/v1}; a trailing {@code /} is ignored
     */
    @Autowired
    public ProblemHandler(@Value("${charter.api.base-path:/api/v1}") String basePath) {
        this.basePath = basePath.endsWith("/") ? basePath.substring(0, basePath.length() - 1) : basePath;
    }

    /**
     * The server prefix without its trailing slash ({@code /api/v1}) is a {@code 308 Permanent Redirect} to the API
     * root, {@code /api/v1/}, with no body (J11): a client that drops the slash still reaches the root, and keeps its
     * method. A path outside the API that matches nothing ({@code GET /}, {@code GET /info}) is the 404 problem without a
     * code, whose detail points to the API root (#454); a path inside the API that matches nothing stays the bare 404.
     */
    @Override
    protected @Nullable ResponseEntity<Object> handleNoResourceFoundException(
            NoResourceFoundException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String path = pathOf(request);
        if (basePath.equals(path)) {
            return toTheRoot(request);
        }
        return outsideTheApi(path)
                ? Problems.withDetail(status, headers, pointer())
                : super.handleNoResourceFoundException(ex, headers, status, request);
    }

    /** As {@link #handleNoResourceFoundException}, for a dispatcher that reports no handler instead (#454). */
    @Override
    protected @Nullable ResponseEntity<Object> handleNoHandlerFoundException(
            NoHandlerFoundException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String path = pathOf(request);
        if (basePath.equals(path)) {
            return toTheRoot(request);
        }
        return outsideTheApi(path)
                ? Problems.withDetail(status, headers, pointer())
                : super.handleNoHandlerFoundException(ex, headers, status, request);
    }

    private ResponseEntity<Object> toTheRoot(WebRequest request) {
        String context = request instanceof ServletWebRequest servlet
                ? servlet.getRequest().getContextPath()
                : "";
        return ResponseEntity.status(HttpStatus.PERMANENT_REDIRECT)
                .header(HttpHeaders.LOCATION, context + basePath + "/")
                .build();
    }

    private static @Nullable String pathOf(WebRequest request) {
        if (!(request instanceof ServletWebRequest servlet)) {
            return null;
        }
        HttpServletRequest http = servlet.getRequest();
        return PATHS.getPathWithinApplication(http);
    }

    private boolean outsideTheApi(@Nullable String path) {
        return path != null && !path.equals(basePath) && !path.startsWith(basePath + "/");
    }

    private String pointer() {
        return "This service answers under " + basePath + "/; start at GET " + basePath + "/.";
    }

    /**
     * Answers an exception nothing else handles with the {@code internal_error} refusal, and logs it: the body
     * says nothing about it.
     *
     * @param unexpected the exception
     * @return the {@code application/problem+json} 500 response
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> unexpected(Exception unexpected) {
        logger.error("Unexpected failure", unexpected);
        return Problems.of(HttpStatus.INTERNAL_SERVER_ERROR, HttpHeaders.EMPTY);
    }

    /**
     * A request parameter a controller refuses, such as a kind filter that names no listed kind or a malformed page
     * cursor: the 400 problem without a code, whose detail names the parameter, its value and what it accepts (#411).
     *
     * @param refused the refusal
     * @return the {@code application/problem+json} 400
     */
    @ExceptionHandler(InvalidParameter.class)
    public ResponseEntity<Object> refusedParameter(InvalidParameter refused) {
        return Problems.badRequest(refused.detail());
    }

    /**
     * A request parameter that breaks a bound the contract declares (a {@code pageSize} of 0, an empty path segment) is
     * a malformed request: the 400 problem without a code, whose detail names each broken parameter in the service's own
     * words ({@link InvalidParameter}, #411), so no validator message reaches the wire. The generated interfaces are
     * {@code @Validated}, so the method validation proxy refuses the call before any controller runs, with this
     * exception; every controller gets the same answer. A violation that is not on a parameter, such as one on a return
     * value, is the service's own failure: the 500 {@code internal_error}, logged.
     *
     * @param invalid the violations
     * @return the {@code application/problem+json} 400, or the 500 when a violation is not on a parameter
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Object> invalidParameter(ConstraintViolationException invalid) {
        if (!invalid.getConstraintViolations().stream().allMatch(ProblemHandler::onParameter)) {
            return unexpected(invalid);
        }
        List<String> details = InvalidParameter.details(invalid.getConstraintViolations());
        return details.isEmpty()
                ? Problems.of(HttpStatus.BAD_REQUEST, HttpHeaders.EMPTY)
                : Problems.badRequest(String.join(" ", details));
    }

    /**
     * A request body a guard found to break its schema: the {@code 400} problem without a code whose violations name each
     * breach at its JSON Pointer (J11).
     *
     * @param invalid the refusal
     * @return the {@code application/problem+json} 400
     */
    @ExceptionHandler(InvalidBody.class)
    public ResponseEntity<Object> invalidBody(InvalidBody invalid) {
        return Problems.invalidBody(invalid.violations());
    }

    /**
     * A request body that bean validation refuses (a required member left out, a value outside its pattern or length):
     * the {@code 400} problem without a code, with one violation per broken constraint at its JSON Pointer, sorted by
     * pointer (J11). Before, it was the bare {@code 400}.
     */
    @Override
    protected @Nullable ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<RefusalViolation> violations = new ArrayList<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            String pointer = BodyViolations.pointerOfProperty(error.getField());
            violations.add(
                    error.contains(ConstraintViolation.class)
                            ? BodyViolations.ofConstraint(pointer, error.unwrap(ConstraintViolation.class))
                            : new RefusalViolation(
                                    pointer, "invalid_value", "The value at '" + pointer + "' is not accepted."));
        }
        if (violations.isEmpty()) {
            return super.handleMethodArgumentNotValid(ex, headers, status, request);
        }
        violations.sort(Comparator.comparing(RefusalViolation::pointer));
        return Problems.invalidBody(violations);
    }

    /**
     * A request body the converter cannot read: when the parser names where (a member the schema does not declare, a
     * value of another type), the {@code 400} problem without a code with that one violation (J11); otherwise the
     * {@code 400} whose detail says the body is not JSON of the operation's schema.
     */
    @Override
    protected @Nullable ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Throwable cause = ex.getCause();
        if (cause instanceof UnrecognizedPropertyException unknown) {
            return Problems.invalidBody(List.of(BodyViolations.unknownMember(pointerOf(unknown.getPath()))));
        }
        if (cause instanceof MismatchedInputException mismatched
                && !mismatched.getPath().isEmpty()) {
            return Problems.invalidBody(List.of(
                    BodyViolations.unreadable(pointerOf(mismatched.getPath()), "of the type its schema declares")));
        }
        return Problems.badRequest("The request body is missing, or is not JSON of the operation's schema.");
    }

    private static String pointerOf(List<JacksonException.Reference> path) {
        StringBuilder pointer = new StringBuilder();
        for (JacksonException.Reference reference : path) {
            String name = reference.getPropertyName();
            pointer.append('/')
                    .append(
                            name == null
                                    ? String.valueOf(reference.getIndex())
                                    : BodyViolations.escaped(BodyViolations.capped(name)));
        }
        return pointer.toString();
    }

    /**
     * A query, path or header value that cannot be converted to its parameter's type ({@code pageSize=abc}): the 400
     * problem whose detail names the parameter and its value (#411).
     */
    @Override
    protected @Nullable ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (ex instanceof MethodArgumentTypeMismatchException mismatch && mismatch.getRequiredType() != null) {
            Optional<InvalidParameter> refused =
                    InvalidParameter.ofType(mismatch.getParameter(), mismatch.getValue(), mismatch.getRequiredType());
            if (refused.isPresent()) {
                return refusedParameter(refused.get());
            }
        }
        return super.handleTypeMismatch(ex, headers, status, request);
    }

    /** A required query parameter the request does not carry: the 400 problem that names it (#411). */
    @Override
    protected @Nullable ResponseEntity<Object> handleMissingServletRequestParameter(
            MissingServletRequestParameterException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        return refusedParameter(InvalidParameter.missing(InvalidParameter.In.QUERY, ex.getParameterName()));
    }

    // A violation on a parameter, or on an element of a list parameter (the repeated query value env), is
    // the request's; one on a return value is the service's own.
    private static boolean onParameter(ConstraintViolation<?> violation) {
        ElementKind last = null;
        boolean parameter = false;
        for (Path.Node node : violation.getPropertyPath()) {
            last = node.getKind();
            parameter |= last == ElementKind.PARAMETER;
        }
        return last == ElementKind.PARAMETER
                || last == ElementKind.CROSS_PARAMETER
                || (last == ElementKind.CONTAINER_ELEMENT && parameter);
    }

    /**
     * Logs every server error this handler resolves, with its exception, before the response is built: the
     * {@code internal_error} detail says the failure is logged, and the base class logs only when the response
     * is already committed. The exceptions of {@link #unexpected} are logged there, so none is logged twice.
     *
     * <p>A {@code 501} is no failure: only a reserved operation answers it, by design (ADR-0020 D8). A handler that
     * ever answers {@code 501} for a real gap must not rely on this exclusion. The 501 is logged
     * at {@code DEBUG} with the request, without a stack trace, and raises no operator alert (#406).
     */
    @Override
    protected @Nullable ResponseEntity<Object> handleExceptionInternal(
            Exception ex, @Nullable Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        if (statusCode.value() == HttpStatus.NOT_IMPLEMENTED.value()) {
            if (logger.isDebugEnabled()) {
                logger.debug("501 Not Implemented: " + request.getDescription(false));
            }
        } else if (statusCode.is5xxServerError()) {
            logger.error("Server error " + statusCode.value(), ex);
        }
        return super.handleExceptionInternal(ex, body, headers, statusCode, request);
    }

    /**
     * A representation the request does not accept is the code-less {@code 406} problem, and it varies with the
     * request's {@code Accept} as the answers it stands in for do ({@code Vary: Accept}, RFC 9110 section 12.5.5), so a
     * cache never serves it to a client that accepts what the resource can produce (#451).
     */
    @Override
    protected @Nullable ResponseEntity<Object> handleHttpMediaTypeNotAcceptable(
            HttpMediaTypeNotAcceptableException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        HttpHeaders varying = new HttpHeaders();
        varying.putAll(headers);
        varying.add(HttpHeaders.VARY, HttpHeaders.ACCEPT);
        return super.handleHttpMediaTypeNotAcceptable(ex, varying, status, request);
    }

    /** Every response of {@link ResponseEntityExceptionHandler} becomes the closed problem of its status. */
    @Override
    protected ResponseEntity<Object> createResponseEntity(
            @Nullable Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        return Problems.of(statusCode, headers);
    }
}
