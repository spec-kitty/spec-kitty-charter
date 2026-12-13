package ai.speckitty.charter.packs.infra.api;

import ai.speckitty.charter.kernel.domain.RefusalViolation;
import ai.speckitty.charter.web.BodyViolations;
import ai.speckitty.charter.web.JsonBodyGuard;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.lang.reflect.Method;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.jspecify.annotations.Nullable;
import org.springframework.http.MediaType;
import tools.jackson.core.JacksonException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.core.exc.StreamReadException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Judges a flat JSON request body against the generated DTO of its schema, as the contract declares it, before the
 * converter reads it (J11): every breach is found in one pass, so a client fixes the body in one round trip. The members
 * the DTO declares are its {@code @JsonProperty} getters; a getter with {@code @NotNull} is required, and a string
 * member's {@code @Pattern} and {@code @Size} are its pattern and length; an enum member accepts its constants' wire
 * values. A body that is not a JSON object, a member repeated in it, a member the schema does not declare, a
 * {@code null}, a value of another JSON type, a value outside its list, pattern or length, and a required member left
 * out are each a violation ({@link BodyViolations}). Only scalar members are judged: a DTO with nested objects or lists
 * is not one this judges.
 */
final class BodySchema {

    /** The contract patterns compiled for re2j, by their text. */
    private static final java.util.concurrent.ConcurrentMap<String, com.google.re2j.Pattern> LINEAR =
            new java.util.concurrent.ConcurrentHashMap<>();

    private static final JsonMapper TREE = JsonMapper.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .build();

    private final Map<String, Method> members;

    /**
     * The schema of a generated DTO.
     *
     * @param dto the DTO class
     */
    BodySchema(Class<?> dto) {
        Map<String, Method> declared = new TreeMap<>();
        for (Method method : dto.getMethods()) {
            JsonProperty property = method.getAnnotation(JsonProperty.class);
            if (property != null && method.getParameterCount() == 0) {
                declared.put(property.value(), method);
            }
        }
        // Kept in name order, so the required members left out are listed in a stable order.
        this.members = Collections.unmodifiableMap(declared);
    }

    /**
     * Every breach of the body, in document order, then each required member left out, by name.
     *
     * @param body the body
     * @param contentType the request's content type, whose charset the body is read in; null when it has none
     * @return the violations; empty when the body is well formed
     */
    List<RefusalViolation> violations(byte[] body, @Nullable MediaType contentType) {
        JsonNode tree;
        try {
            tree = read(body, contentType);
        } catch (StreamReadException unreadable) {
            if (String.valueOf(unreadable.getOriginalMessage()).startsWith("Duplicate Object property")) {
                String pointer = unreadable.processor() == null
                        ? ""
                        : unreadable
                                .processor()
                                .streamReadContext()
                                .pathAsPointer()
                                .toString();
                return List.of(new RefusalViolation(
                        pointer, "duplicate_member", "The body repeats the member '" + pointer + "'."));
            }
            return List.of(BodyViolations.unreadable("", "JSON"));
        } catch (JacksonException notJson) {
            return List.of(BodyViolations.unreadable("", "JSON"));
        }
        if (tree == null || !tree.isObject()) {
            return List.of(BodyViolations.unreadable("", "a JSON object"));
        }
        List<RefusalViolation> violations = new ArrayList<>();
        for (Map.Entry<String, JsonNode> member : tree.properties()) {
            String pointer = "/" + BodyViolations.escaped(BodyViolations.capped(member.getKey()));
            Method getter = members.get(member.getKey());
            if (getter == null) {
                violations.add(BodyViolations.unknownMember(pointer));
            } else if (member.getValue().isNull()) {
                violations.add(BodyViolations.nullValue(pointer));
            } else {
                judge(pointer, member.getValue(), getter, violations);
            }
        }
        members.forEach((name, getter) -> {
            if (getter.isAnnotationPresent(NotNull.class) && !tree.has(name)) {
                violations.add(BodyViolations.missingMember("/" + BodyViolations.escaped(name)));
            }
        });
        return violations;
    }

    private static void judge(String pointer, JsonNode value, Method getter, List<RefusalViolation> violations) {
        Class<?> type = getter.getReturnType();
        if (type.isEnum()) {
            List<String> accepted =
                    Arrays.stream(type.getEnumConstants()).map(String::valueOf).toList();
            if (!value.isString()) {
                violations.add(BodyViolations.unreadable(pointer, "a string"));
            } else if (!accepted.contains(value.asString())) {
                violations.add(BodyViolations.notOneOf(pointer, value.asString(), accepted));
            }
            return;
        }
        if (type != String.class) {
            return;
        }
        if (!value.isString()) {
            violations.add(BodyViolations.unreadable(pointer, "a string"));
            return;
        }
        String text = value.asString();
        Size size = getter.getAnnotation(Size.class);
        int length = text.length();
        if (size != null && (length < size.min() || length > size.max())) {
            violations.add(BodyViolations.lengthOutOfRange(pointer, length, size));
            return;
        }
        Pattern pattern = getter.getAnnotation(Pattern.class);
        if (pattern != null && !linear(pattern.regexp()).matcher(text).matches()) {
            violations.add(BodyViolations.patternMismatch(pointer, pattern.regexp()));
        }
    }

    /**
     * The contract pattern compiled for re2j, which matches in linear time: the text is request input, so a backtracking
     * engine would be a denial-of-service surface. The contract's patterns use no lookaround or backreference, which
     * re2j does not support. Compiled once per pattern.
     */
    private static com.google.re2j.Pattern linear(String regexp) {
        return LINEAR.computeIfAbsent(regexp, com.google.re2j.Pattern::compile);
    }

    private static JsonNode read(byte[] body, @Nullable MediaType contentType) {
        Charset charset = contentType == null ? null : contentType.getCharset();
        return charset == null || JsonBodyGuard.detectsItself(charset)
                ? TREE.readTree(body)
                : TREE.readTree(new String(body, charset));
    }
}
