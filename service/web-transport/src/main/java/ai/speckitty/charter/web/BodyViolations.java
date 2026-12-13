package ai.speckitty.charter.web;

import ai.speckitty.charter.kernel.domain.RefusalViolation;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.lang.annotation.Annotation;
import java.util.List;
import java.util.regex.Matcher;
import org.jspecify.annotations.Nullable;

/**
 * The violations of a request body that breaks its schema (J11), in the service's own words: each names the JSON
 * Pointer of the breach and a stable code, so no validator or parser message reaches the wire. The codes:
 *
 * <ul>
 *   <li>{@code missing_member}: a required member is absent;
 *   <li>{@code unknown_member}: the schema declares no such member;
 *   <li>{@code null_value}: a member is {@code null}, which is never a value;
 *   <li>{@code not_one_of}: a value outside the member's closed list;
 *   <li>{@code pattern_mismatch}: a string outside the member's pattern, which the detail quotes;
 *   <li>{@code length_out_of_range}: a string shorter or longer than the member allows;
 *   <li>{@code unreadable_body}: a value of another JSON type than the one declared, or a body that is not JSON;
 *   <li>{@code invalid_value}: any other constraint of the schema.
 * </ul>
 */
public final class BodyViolations {

    private static final int MAX_NAME_CODE_POINTS = 64;

    private static final java.util.regex.Pattern INDEX = java.util.regex.Pattern.compile("\\[(\\d+)]");

    private BodyViolations() {}

    /**
     * A required member the body leaves out.
     *
     * @param pointer the member's pointer
     * @return the violation
     */
    public static RefusalViolation missingMember(String pointer) {
        return new RefusalViolation(
                pointer, "missing_member", "The body has no member '" + pointer + "', which is required.");
    }

    /**
     * A member the schema does not declare.
     *
     * @param pointer the member's pointer
     * @return the violation
     */
    public static RefusalViolation unknownMember(String pointer) {
        return new RefusalViolation(
                pointer,
                "unknown_member",
                "The body has a member '" + InvalidParameter.quoted(pointer) + "' its schema does not declare.");
    }

    /**
     * A member whose value is {@code null}.
     *
     * @param pointer the member's pointer
     * @return the violation
     */
    public static RefusalViolation nullValue(String pointer) {
        return new RefusalViolation(
                pointer,
                "null_value",
                "The value at '" + pointer + "' is null; null is never a value: an optional member is left out.");
    }

    /**
     * A value outside a closed list.
     *
     * @param pointer the value's pointer
     * @param value the value sent
     * @param accepted the values the member accepts
     * @return the violation
     */
    public static RefusalViolation notOneOf(String pointer, String value, List<String> accepted) {
        return new RefusalViolation(
                pointer,
                "not_one_of",
                "The value at '" + pointer + "' is \"" + InvalidParameter.quoted(value) + "\", "
                        + InvalidParameter.oneOf(accepted) + ".");
    }

    /**
     * A value of another JSON type than the one its schema declares, or a body that is not JSON at all.
     *
     * @param pointer the value's pointer; empty for the whole body
     * @param expected what the schema declares there, for example {@code a string}
     * @return the violation
     */
    public static RefusalViolation unreadable(String pointer, String expected) {
        return new RefusalViolation(
                pointer,
                "unreadable_body",
                pointer.isEmpty()
                        ? "The body is not " + expected + "."
                        : "The value at '" + pointer + "' is not " + expected + ".");
    }

    /**
     * The violation of one broken constraint, at its pointer.
     *
     * @param pointer the pointer of the value the constraint is on
     * @param violation what bean validation found
     * @return the violation, in the service's words
     */
    public static RefusalViolation ofConstraint(String pointer, ConstraintViolation<?> violation) {
        Annotation constraint = violation.getConstraintDescriptor().getAnnotation();
        @Nullable Object value = violation.getInvalidValue();
        if (value == null || constraint instanceof NotNull) {
            // Bean validation sees a member left out and one sent as null alike; a body guard that reads the JSON tells
            // them apart (null_value), this cannot.
            return new RefusalViolation(
                    pointer, "missing_member", "The member '" + pointer + "' is missing or null; it is required.");
        }
        if (constraint instanceof Pattern pattern) {
            return patternMismatch(pointer, pattern.regexp());
        }
        if (constraint instanceof Size size && value instanceof CharSequence text) {
            return lengthOutOfRange(pointer, text.length(), size);
        }
        if (constraint instanceof Size size && value instanceof java.util.Collection<?> items) {
            return new RefusalViolation(
                    pointer,
                    "invalid_value",
                    "The list at '" + pointer + "' has " + items.size() + " item(s); it must have " + rule(size) + ".");
        }
        return new RefusalViolation(
                pointer, "invalid_value", "The value at '" + pointer + "' is not one its schema accepts.");
    }

    /**
     * A string outside its member's pattern; the detail names the pattern, not the value.
     *
     * @param pointer the value's pointer
     * @param regexp the pattern the contract declares
     * @return the violation
     */
    public static RefusalViolation patternMismatch(String pointer, String regexp) {
        return new RefusalViolation(
                pointer,
                "pattern_mismatch",
                "The value at '" + pointer + "' does not match the pattern " + regexp + ".");
    }

    /**
     * A string shorter or longer than its member allows.
     *
     * @param pointer the value's pointer
     * @param length the value's length, in UTF-16 code units as bean validation counts it
     * @param size the bound the contract declares
     * @return the violation
     */
    public static RefusalViolation lengthOutOfRange(String pointer, int length, Size size) {
        return new RefusalViolation(
                pointer,
                "length_out_of_range",
                "The value at '" + pointer + "' is " + length + " characters long; it must be " + rule(size) + ".");
    }

    private static String rule(Size size) {
        if (size.max() == Integer.MAX_VALUE) {
            return "at least " + size.min();
        }
        return size.min() == 0 ? "at most " + size.max() : size.min() + " to " + size.max();
    }

    /**
     * The RFC 6901 pointer of a bean property path whose members are named as on the wire, for example
     * {@code patterns[0].name} to {@code /patterns/0/name}.
     *
     * @param propertyPath the path; empty for the whole object
     * @return the pointer
     */
    public static String pointerOfProperty(String propertyPath) {
        if (propertyPath.isEmpty()) {
            return "";
        }
        StringBuilder pointer = new StringBuilder();
        String dotted = INDEX.matcher(propertyPath).replaceAll(Matcher.quoteReplacement(".") + "$1");
        for (String segment : dotted.split("\\.", -1)) {
            pointer.append('/').append(escaped(segment));
        }
        return pointer.toString();
    }

    /**
     * A member name cut after 64 code points, as the detail cuts the pointer it quotes, so a request cannot make the
     * pointer longer than the detail.
     *
     * @param member the member name
     * @return the name, or its first 64 code points
     */
    public static String capped(String member) {
        return member.codePointCount(0, member.length()) <= MAX_NAME_CODE_POINTS
                ? member
                : member.substring(0, member.offsetByCodePoints(0, MAX_NAME_CODE_POINTS));
    }

    /**
     * A member name as one token of a pointer (RFC 6901: {@code ~} as {@code ~0}, {@code /} as {@code ~1}).
     *
     * @param member the member name
     * @return the token
     */
    public static String escaped(String member) {
        return member.replace("~", "~0").replace("/", "~1");
    }
}
