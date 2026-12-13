package ai.speckitty.charter.web;

import ai.speckitty.charter.api.model.Problem;
import ai.speckitty.charter.api.model.RefusalViolation;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/**
 * The body of a failure that is not a charter refusal. A 500 is the {@code internal_error} refusal, as every 500
 * of the contract is a {@code CharterRefusal}. Any other status is a {@code Problem} of the status's title and
 * the status: no {@code code}, as no refusal applies, and no {@code detail} unless the service wrote it, so neither a
 * framework's wording nor an exception message reaches the wire. The service writes a detail on two answers: the
 * {@code 400} of a refused request parameter or precondition header ({@link InvalidParameter}, #411), the {@code 400}
 * of a request body that breaks its schema, which lists each breach as a violation ({@link InvalidBody}, J11), and the
 * {@code 404} of a path outside the API, which points to the API root (#454).
 */
public final class Problems {

    /** The most violations a problem lists (the contract's {@code maxItems}). */
    static final int MAX_VIOLATIONS = 100;

    private Problems() {}

    /**
     * The problem response of {@code status}.
     *
     * @param status an error status, 4xx or 5xx
     * @param headers headers the response keeps, such as {@code Allow}; its content type is replaced
     * @return the {@code application/problem+json} response: a {@code CharterRefusal} for 500, a {@code Problem}
     *     otherwise
     */
    public static ResponseEntity<Object> of(HttpStatusCode status, HttpHeaders headers) {
        HttpHeaders kept = new HttpHeaders();
        kept.putAll(headers);
        kept.setContentType(MediaType.APPLICATION_PROBLEM_JSON);
        Object body = status.value() == HttpStatus.INTERNAL_SERVER_ERROR.value()
                ? RefusalHandler.internalError().getBody()
                : new Problem(title(status), status.value());
        return ResponseEntity.status(status).headers(kept).body(body);
    }

    /**
     * The {@code 400} of a refused request parameter: a {@code Problem} without a code, whose detail the service wrote.
     *
     * @param detail the {@link InvalidParameter#detail()} of the parameter, or several joined
     * @return the {@code application/problem+json} response
     */
    public static ResponseEntity<Object> badRequest(String detail) {
        return withDetail(HttpStatus.BAD_REQUEST, HttpHeaders.EMPTY, detail);
    }

    /**
     * The {@code 400} of a request body that breaks its schema: a {@code Problem} without a code, whose detail counts
     * the breaches and whose {@code violations} name each one at its JSON Pointer, the first {@value #MAX_VIOLATIONS}
     * of them; the detail then ends with the count of those left out.
     *
     * @param violations the breaches, at least one
     * @return the {@code application/problem+json} response
     */
    public static ResponseEntity<Object> invalidBody(
            List<ai.speckitty.charter.kernel.domain.RefusalViolation> violations) {
        int more = violations.size() - MAX_VIOLATIONS;
        ResponseEntity<Object> answer = withDetail(
                HttpStatus.BAD_REQUEST,
                HttpHeaders.EMPTY,
                "The request body breaks its schema in " + violations.size() + " place(s)."
                        + (more > 0 ? " " + more + " more violations are not listed." : ""));
        Problem problem = (Problem) java.util.Objects.requireNonNull(answer.getBody());
        problem.setViolations(violations.stream()
                .limit(MAX_VIOLATIONS)
                .map(violation -> new RefusalViolation(violation.pointer(), violation.code(), violation.detail()))
                .toList());
        return answer;
    }

    /**
     * A {@code Problem} of a 4xx status without a code, whose detail the service wrote.
     *
     * @param status a 4xx status
     * @param headers headers the response keeps; its content type is replaced
     * @param detail the service's own sentence
     * @return the {@code application/problem+json} response
     */
    public static ResponseEntity<Object> withDetail(HttpStatusCode status, HttpHeaders headers, String detail) {
        HttpHeaders kept = new HttpHeaders();
        kept.putAll(headers);
        kept.setContentType(MediaType.APPLICATION_PROBLEM_JSON);
        Problem problem = new Problem(title(status), status.value());
        problem.setDetail(detail);
        return ResponseEntity.status(status).headers(kept).body(problem);
    }

    /**
     * The reason phrase of a known status; {@code HTTP <n>} for a status the HTTP registry does not name.
     *
     * @param status the status
     * @return its title
     */
    public static String title(HttpStatusCode status) {
        HttpStatus known = HttpStatus.resolve(status.value());
        return known == null ? "HTTP " + status.value() : known.getReasonPhrase();
    }
}
