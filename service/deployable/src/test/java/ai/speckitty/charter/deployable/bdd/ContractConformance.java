package ai.speckitty.charter.deployable.bdd;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.snakeyaml.engine.v2.api.Load;
import org.snakeyaml.engine.v2.api.LoadSettings;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;

/**
 * Checks a response against the split contract on the test classpath ({@code contract/charter/openapi.yaml} and
 * the vendored {@code contract/_shared} components): the response the operation declares for the status, or its
 * {@code default}, must list the response's content type, and the body must validate against that content's
 * schema. A response is found by path template and method: a literal path beside a templated one (a
 * {@code PUT} on {@code .../directive/{artifactId}} beside a {@code GET} on {@code .../{kind}/{artifactId}}) is
 * checked against the operation that defines the method. A path no operation defines for the method must answer the
 * shared {@code Problem} response, the only non-2xx body of any module.
 *
 * <p>The validator covers the JSON Schema keywords the contract uses: {@code $ref} (to a whole file),
 * {@code allOf}, {@code oneOf}, {@code anyOf}, {@code not}, {@code if} with {@code then} and {@code else} (the rule
 * that only a tension edge carries words and reconcilers, ADR-0045 decision 9), {@code const} (a string), {@code type}
 * (one name or a list), {@code properties}, {@code required},
 * {@code additionalProperties} ({@code false}, or a schema each undeclared member is checked against: a map such as
 * {@code Links}; {@code true}, {@code {}}, a mapping of annotations only and {@code null} are refused, so the contract
 * stays closed),
 * {@code items}, {@code propertyNames} (each member name, as a string), {@code enum}, {@code pattern}, {@code minLength}, {@code maxLength}, {@code minItems},
 * {@code maxItems},
 * {@code minimum} and {@code maximum}. Any other keyword fails the check, so a constraint the contract adds is
 * never ignored in silence: the check walks every schema of the contract once when it is built, not only the
 * ones a body reaches. The contract tree is a constructor argument, so the fail-closed branches are tested over
 * fixtures.
 *
 * <p>A {@code 405} of a method a path of the contract does not define ({@code removed-routes.feature}) is routed through
 * here as a path no operation defines for the method: the shared {@code Problem}; its {@code Allow} header is pinned in
 * {@code ProblemResponsesTest}. Not routed through here, as no scenario can provoke them: the container's
 * {@code /error} page, pinned in {@code ProblemResponsesTest}; and what Tomcat answers before
 * routing (a malformed path, a missing {@code Host}, an oversized header, {@code TRACE}), pinned in
 * {@code ConnectorErrorsTest}. Both assert the closed {@code Problem} body literally.
 */
final class ContractConformance {

    private static final String OPENAPI = "charter/openapi.yaml";
    private static final String SHARED_PROBLEM = "_shared/responses/Problem.yaml";
    private static final Set<String> CONSTRAINTS = Set.of(
            "type",
            "const",
            "required",
            "enum",
            "pattern",
            "minLength",
            "maxLength",
            "minItems",
            "maxItems",
            "minimum",
            "maximum");
    private static final Set<String> ANNOTATIONS = Set.of("title", "description", "examples", "format");
    private static final Set<String> METHODS =
            Set.of("get", "put", "post", "delete", "options", "head", "patch", "trace");

    private final Path root;
    private final Map<String, Map<String, Object>> documents = new HashMap<>();

    /** The contract on the test classpath, the {@code contract} directory the test resources hold. */
    ContractConformance() {
        this(classpathRoot());
    }

    /**
     * The contract under {@code root}, for example a fixture: {@code charter/openapi.yaml} and the
     * {@code _shared} components below it.
     *
     * @param root the directory that holds {@code charter/} and {@code _shared/}
     */
    ContractConformance(Path root) {
        this.root = root;
        vetEverySchema();
    }

    /**
     * The contract's version.
     *
     * @return the {@code info.version} of {@code charter/openapi.yaml}
     */
    String version() {
        return String.valueOf(mapping(document(OPENAPI).get("info"), "info").get("version"));
    }

    /**
     * Walks every schema of the contract once: each file below a {@code schemas} directory, and each schema of
     * a response, whether the response sits in a {@code responses} directory or in an operation. A keyword the
     * check does not implement fails here, whether or not a body ever walks the schema that holds it.
     */
    private void vetEverySchema() {
        Set<String> vetted = new HashSet<>();
        try (Stream<Path> files = Files.walk(root)) {
            for (Path file : files.filter(Files::isRegularFile).sorted().toList()) {
                String name = file.getFileName().toString();
                String directory = String.valueOf(file.getParent().getFileName());
                String resource = root.relativize(file).toString().replace(File.separatorChar, '/');
                if (!name.endsWith(".yaml") || name.equals("_index.yaml")) {
                    continue;
                }
                if (directory.equals("schemas")) {
                    vetFile(resource, vetted);
                } else if (directory.equals("responses")) {
                    vetResponse(new Located(document(resource), resource), vetted);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        if (Files.isRegularFile(root.resolve(OPENAPI))) {
            vetOperations(vetted);
        }
    }

    private void vetOperations(Set<String> vetted) {
        for (Map.Entry<String, Object> entry :
                mapping(document(OPENAPI).get("paths"), "paths").entrySet()) {
            Located item = resolve(new Located(mapping(entry.getValue(), entry.getKey()), OPENAPI));
            for (Object operation : item.node().values()) {
                if (operation instanceof Map<?, ?> map && map.get("responses") != null) {
                    for (Map.Entry<String, Object> response : mapping(
                                    map.get("responses"), entry.getKey() + " responses")
                            .entrySet()) {
                        vetResponse(
                                resolve(new Located(mapping(response.getValue(), entry.getKey()), item.file())),
                                vetted);
                    }
                }
            }
        }
    }

    private void vetResponse(Located response, Set<String> vetted) {
        if (response.node().get("content") == null) {
            return;
        }
        for (Object media : mapping(response.node().get("content"), response.file() + " content")
                .values()) {
            Object schema = mapping(media, response.file()).get("schema");
            if (schema != null) {
                vetNode(new Located(mapping(schema, response.file() + " schema"), response.file()), vetted);
            }
        }
    }

    private void vetFile(String resource, Set<String> vetted) {
        if (vetted.add(resource)) {
            vetNode(new Located(document(resource), resource), vetted);
        }
    }

    private void vetNode(Located schema, Set<String> vetted) {
        if (schema.node().containsKey("$ref")) {
            vetFile(resolve(schema).file(), vetted);
            return;
        }
        for (Map.Entry<String, Object> keyword : schema.node().entrySet()) {
            String key = keyword.getKey();
            Object argument = keyword.getValue();
            switch (key) {
                case "allOf", "oneOf", "anyOf" -> {
                    for (Object branch : list(argument, schema.file() + " " + key)) {
                        vetNode(new Located(mapping(branch, schema.file() + " " + key), schema.file()), vetted);
                    }
                }
                case "not", "if", "then", "else" ->
                    vetNode(new Located(mapping(argument, schema.file() + " " + key), schema.file()), vetted);
                case "properties" -> {
                    for (Map.Entry<String, Object> property :
                            mapping(argument, schema.file() + " properties").entrySet()) {
                        vetNode(new Located(mapping(property.getValue(), property.getKey()), schema.file()), vetted);
                    }
                }
                case "items", "propertyNames" ->
                    vetNode(new Located(mapping(argument, schema.file() + " " + key), schema.file()), vetted);
                case "additionalProperties" -> {
                    if (isSchema(argument)) {
                        vetNode(
                                new Located(mapping(argument, schema.file() + " additionalProperties"), schema.file()),
                                vetted);
                    } else if (!Boolean.FALSE.equals(argument)) {
                        throw new AssertionError(schema.file()
                                + ": only additionalProperties: false or a schema is supported, not " + argument);
                    }
                }
                default -> {
                    if (!CONSTRAINTS.contains(key) && !key.startsWith("x-") && !ANNOTATIONS.contains(key)) {
                        throw new AssertionError(
                                schema.file() + " uses the keyword '" + key + "', which this check does not implement");
                    }
                }
            }
        }
    }

    private static Path classpathRoot() {
        URL url = ContractConformance.class.getClassLoader().getResource("contract");
        if (url == null) {
            throw new AssertionError("the contract directory is not on the test classpath");
        }
        try {
            return Path.of(url.toURI());
        } catch (URISyntaxException e) {
            throw new AssertionError("the contract directory has no file location: " + url, e);
        }
    }

    /**
     * The contract violations of one response; empty when it conforms.
     *
     * @param method the request method, for example {@code get}
     * @param path the request path below the server prefix, without a query
     * @param status the response status
     * @param contentType the response content type, or {@code null} when there is none
     * @param body the response body as JSON, or {@code null} when it is empty or not JSON; a declared media type that is
     *     not JSON (YAML text) is not read as JSON
     * @return what does not conform, one sentence each
     */
    List<String> violations(
            String method, String path, int status, @Nullable String contentType, @Nullable JsonNode body) {
        Located response = response(method, path, status);
        if (response.node().get("content") == null) {
            // A response declared without content (a 204, a 304) conforms when it has no body.
            return body == null && contentType == null
                    ? List.of()
                    : List.of(response.file() + " declares no content for " + status + ", but the answer has a body");
        }
        Map<String, Object> content = mapping(response.node().get("content"), response.file() + " content");
        String mediaType = contentType == null ? "" : contentType.split(";", 2)[0].strip();
        Object media = content.get(mediaType);
        if (media == null) {
            // A payload is declared by a media range (*/*): the answer's own type is then any type the range covers.
            media = content.get(rangeOf(mediaType, content.keySet()));
        }
        if (media == null) {
            return List.of(response.file() + " declares no content of type '" + mediaType + "' for " + status
                    + "; it declares " + content.keySet());
        }
        if (isBinary(mapping(media, response.file()).get("schema"))) {
            // A binary payload's bytes are whatever the pack holds: the scenarios compare them byte for byte.
            return List.of();
        }
        if (body == null) {
            // A text type (the contract document's application/yaml) is not read as JSON; a JSON type must be JSON.
            return isJson(mediaType) ? List.of("the " + status + " body is not JSON") : List.of();
        }
        Located schema = new Located(
                mapping(mapping(media, response.file()).get("schema"), response.file() + " schema"), response.file());
        List<String> violations = new ArrayList<>();
        validate(body, schema, "$", violations);
        return violations;
    }

    /**
     * The violations of a value against one schema file of the contract, for a document that is not an exchange
     * (the {@code ActivationConfig} corpus, for example).
     *
     * @param schemaResource the schema file, relative to the contract root, for example
     *     {@code charter/schemas/ActivationConfig.yaml}
     * @param value the value
     * @return what does not conform, one sentence each; empty when it conforms
     */
    List<String> schemaViolations(String schemaResource, JsonNode value) {
        List<String> violations = new ArrayList<>();
        validate(value, new Located(document(schemaResource), schemaResource), "$", violations);
        return violations;
    }

    /**
     * The declared media range ({@code type/*} or {@code *}{@code /*}) that covers a concrete media type, the most
     * specific first, or the empty key when none does.
     */
    private static String rangeOf(String mediaType, Set<String> declared) {
        int slash = mediaType.indexOf('/');
        String typeRange = slash > 0 ? mediaType.substring(0, slash) + "/*" : "";
        if (!typeRange.isEmpty() && declared.contains(typeRange)) {
            return typeRange;
        }
        return slash > 0 && declared.contains("*/*") ? "*/*" : "";
    }

    /** Whether a declared schema is a binary string, the schema of a payload's bytes. */
    private static boolean isBinary(@Nullable Object schema) {
        return schema instanceof Map<?, ?> map
                && "string".equals(map.get("type"))
                && "binary".equals(map.get("format"));
    }

    /** Whether a media type is JSON: {@code application/json} or a {@code +json} type such as a problem. */
    private static boolean isJson(String mediaType) {
        return mediaType.equals("application/json") || mediaType.endsWith("+json");
    }

    /**
     * The path template of the operation that answers {@code method} on {@code path}. Every path template that matches
     * the path is a candidate; among those that define the method, the concrete one wins (fewest template segments, as
     * OpenAPI asks). A segment of {@code path} may itself be a template expression such as {@code {packId}}: it
     * matches a template's variable segment, never a literal one.
     *
     * <p>The server prefix itself, without its trailing slash (an empty path below the prefix), is the root's: no
     * OpenAPI path can name it, and {@code getApiRoot} declares the {@code 308} it answers there (J11).
     *
     * @param method the lower-case method, for example {@code get}
     * @param path the path below the server prefix, without a query
     * @return the template, or empty when no operation of the contract defines the method on the path
     */
    Optional<String> operationTemplate(String method, String path) {
        String below = path.isEmpty() ? "/" : path;
        return paths().entrySet().stream()
                .filter(entry -> template(entry.getKey()).matcher(below).matches())
                .filter(entry -> pathItem(entry).node().get(method) != null)
                .map(Map.Entry::getKey)
                .min(Comparator.comparingLong(ContractConformance::templateSegments));
    }

    /**
     * The operation the contract declares for a method and a concrete path, with no fallback: a path or method the
     * contract does not declare is empty, never the shared {@code Problem}. The operation is the one
     * {@link #operationTemplate} names.
     *
     * @param method the request method, for example {@code put}
     * @param path the request path below the server prefix, without a query
     * @return the declared operation, its {@code $ref}s of the path item resolved
     */
    Optional<DeclaredOperation> operation(String method, String path) {
        String lower = method.toLowerCase(Locale.ROOT);
        return operationTemplate(lower, path)
                .map(chosen -> new DeclaredOperation(
                        chosen,
                        mapping(
                                pathItem(Map.entry(chosen, paths().get(chosen)))
                                        .node()
                                        .get(lower),
                                chosen)));
    }

    /**
     * Whether the operation that answers {@code method} on {@code path} is built: the contract declares it, and it
     * carries no {@code x-reserved} (ADR-0020 D8). A reserved operation answers 501 until it is built, so no link may
     * point to it and no scenario can exercise its success answers.
     *
     * @param method the lower-case method, for example {@code get}
     * @param path the path below the server prefix, without a query; a template expression matches a variable segment
     * @return the template of the built operation, or empty when none is declared or the declared one is reserved
     */
    Optional<String> builtOperationTemplate(String method, String path) {
        return operation(method, path).filter(found -> !found.reserved()).map(DeclaredOperation::pathTemplate);
    }

    /**
     * One operation as the contract declares it.
     *
     * @param pathTemplate the path template it is declared under, for example {@code /activations/{activationId}}
     * @param node the operation object
     */
    record DeclaredOperation(String pathTemplate, Map<String, Object> node) {

        /**
         * Whether the operation carries {@code x-reserved} (ADR-0020 D8).
         *
         * @return true when it is reserved
         */
        boolean reserved() {
            return node.get("x-reserved") != null;
        }

        /**
         * Whether the operation declares a response for the status itself, not through {@code default}.
         *
         * @param status the status
         * @return true when it lists the status
         */
        boolean declares(int status) {
            Object responses = node.get("responses");
            return responses instanceof Map<?, ?> map && map.containsKey(String.valueOf(status));
        }
    }

    /**
     * One operation of the contract with the statuses it declares, for the switch gate (ADR-0059 D1).
     *
     * @param operationId the operation's {@code operationId}
     * @param method the lower-case method
     * @param template the path template
     * @param reserved whether it carries {@code x-reserved}
     * @param statuses the statuses its {@code responses} list by number; {@code default} is not a status
     */
    record Operation(String operationId, String method, String template, boolean reserved, Set<Integer> statuses) {}

    /**
     * Every operation the contract declares, reserved or built, with the statuses it lists.
     *
     * @return the operations, by {@code operationId}
     */
    Map<String, Operation> operations() {
        Map<String, Operation> operations = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : paths().entrySet()) {
            for (Map.Entry<String, Object> method : pathItem(entry).node().entrySet()) {
                if (METHODS.contains(method.getKey())) {
                    Operation operation = operation(entry.getKey(), method.getKey(), method.getValue());
                    if (operations.put(operation.operationId(), operation) != null) {
                        throw new IllegalStateException(
                                "operationId " + operation.operationId() + " is declared twice");
                    }
                }
            }
        }
        return operations;
    }

    private Operation operation(String template, String method, Object value) {
        Map<String, Object> node = mapping(value, template);
        if (!(node.get("operationId") instanceof String operationId) || operationId.isBlank()) {
            throw new IllegalStateException(method + " " + template + " declares no operationId");
        }
        Set<Integer> statuses = new HashSet<>();
        for (String status :
                mapping(node.get("responses"), template + " responses").keySet()) {
            if (status.matches("\\d{3}")) {
                statuses.add(Integer.parseInt(status));
            } else if (!status.equals("default")) {
                throw new IllegalStateException(method + " " + template + " declares the response key " + status
                        + ", which is neither a status nor default");
            }
        }
        return new Operation(
                operationId, method, template, new DeclaredOperation(template, node).reserved(), Set.copyOf(statuses));
    }

    private Map<String, Object> paths() {
        return mapping(document(OPENAPI).get("paths"), "paths");
    }

    private Located pathItem(Map.Entry<String, Object> entry) {
        return resolve(new Located(mapping(entry.getValue(), entry.getKey()), OPENAPI));
    }

    /**
     * The response the contract declares for {@code method} on {@code path}: the one of the operation
     * {@link #operationTemplate} names. When no operation defines the method, the shared {@code Problem} response
     * applies.
     */
    private Located response(String method, String path, int status) {
        Optional<String> chosen = operationTemplate(method, path);
        if (chosen.isEmpty()) {
            return new Located(document(SHARED_PROBLEM), SHARED_PROBLEM);
        }
        Located item = pathItem(Map.entry(chosen.get(), paths().get(chosen.get())));
        Map<String, Object> responses =
                mapping(mapping(item.node().get(method), path).get("responses"), path + " responses");
        Object declared =
                Optional.ofNullable(responses.get(String.valueOf(status))).orElseGet(() -> responses.get("default"));
        if (declared == null) {
            throw new AssertionError(item.file() + " declares no " + status + " and no default response");
        }
        return resolve(new Located(mapping(declared, path + " " + status), item.file()));
    }

    private static long templateSegments(String pathTemplate) {
        return Pattern.compile("\\{[^}]+}").matcher(pathTemplate).results().count();
    }

    private static Pattern template(String pathTemplate) {
        StringBuilder regex = new StringBuilder();
        for (String part : pathTemplate.split("\\{[^}]+}", -1)) {
            if (!regex.isEmpty()) {
                regex.append("[^/]+");
            }
            regex.append(Pattern.quote(part));
        }
        return Pattern.compile(regex.toString());
    }

    private void validate(JsonNode value, Located schema, String at, List<String> violations) {
        Located resolved = resolve(schema);
        Map<String, Object> node = resolved.node();
        for (Map.Entry<String, Object> keyword : node.entrySet()) {
            String key = keyword.getKey();
            Object argument = keyword.getValue();
            switch (key) {
                case "allOf" -> {
                    for (Object branch : list(argument, at + " allOf")) {
                        validate(value, new Located(mapping(branch, at), resolved.file()), at, violations);
                    }
                }
                case "oneOf", "anyOf", "not", "if", "then", "else" ->
                    validateCombination(key, value, argument, resolved, at, violations);
                case "properties" -> validateProperties(value, argument, resolved, at, violations);
                case "additionalProperties" -> validateAdditional(value, argument, resolved, at, violations);
                case "items" -> validateItems(value, argument, resolved, at, violations);
                case "propertyNames" -> validatePropertyNames(value, argument, resolved, at, violations);
                default -> {
                    if (CONSTRAINTS.contains(key)) {
                        constrain(value, key, argument, at, violations);
                    } else if (!key.startsWith("x-") && !ANNOTATIONS.contains(key)) {
                        throw new AssertionError(resolved.file() + " uses the keyword '" + key
                                + "', which this check does not implement");
                    }
                }
            }
        }
    }

    private void validateProperties(
            JsonNode value, @Nullable Object argument, Located resolved, String at, List<String> violations) {
        for (Map.Entry<String, Object> property :
                mapping(argument, at + " properties").entrySet()) {
            JsonNode member = value.isObject() ? value.get(property.getKey()) : null;
            if (member != null) {
                validate(
                        member,
                        new Located(mapping(property.getValue(), property.getKey()), resolved.file()),
                        at + "." + property.getKey(),
                        violations);
            }
        }
    }

    /** {@code propertyNames}: each member name of an object, as a string, against the schema. */
    private void validatePropertyNames(
            JsonNode value, @Nullable Object argument, Located resolved, String at, List<String> violations) {
        if (value.isObject()) {
            for (String name : value.propertyNames()) {
                validate(
                        JsonNodeFactory.instance.stringNode(name),
                        new Located(mapping(argument, at + " propertyNames"), resolved.file()),
                        at + " member name '" + name + "'",
                        violations);
            }
        }
    }

    private void validateItems(
            JsonNode value, @Nullable Object argument, Located resolved, String at, List<String> violations) {
        if (value.isArray()) {
            for (int i = 0; i < value.size(); i++) {
                validate(
                        value.get(i),
                        new Located(mapping(argument, at + " items"), resolved.file()),
                        at + "[" + i + "]",
                        violations);
            }
        }
    }

    /** The keywords that combine subschemas: {@code oneOf}, {@code anyOf}, {@code not}, and {@code if} with its branches. */
    private void validateCombination(
            String key,
            JsonNode value,
            @Nullable Object argument,
            Located resolved,
            String at,
            List<String> violations) {
        switch (key) {
            case "oneOf" -> validateOneOf(value, argument, resolved, at, violations);
            case "anyOf" -> validateAnyOf(value, argument, resolved, at, violations);
            case "not" -> {
                if (matches(value, argument, resolved, at)) {
                    violations.add(at + " matches the schema it must not match");
                }
            }
            case "if" -> validateIf(value, argument, resolved, at, violations);
            default -> {
                // then and else are judged with their if; without one, JSON Schema ignores them
            }
        }
    }

    /** Whether the value meets the subschema, with no violation of its own. */
    private boolean matches(JsonNode value, @Nullable Object argument, Located resolved, String at) {
        List<String> branchViolations = new ArrayList<>();
        validate(value, new Located(mapping(argument, at), resolved.file()), at, branchViolations);
        return branchViolations.isEmpty();
    }

    private void validateAnyOf(
            JsonNode value, @Nullable Object argument, Located resolved, String at, List<String> violations) {
        if (list(argument, at + " anyOf").stream().noneMatch(branch -> matches(value, branch, resolved, at))) {
            violations.add(at + " matches none of the anyOf branches");
        }
    }

    /** {@code then} applies when the value meets {@code if}, {@code else} when it does not; either may be absent. */
    private void validateIf(
            JsonNode value, @Nullable Object argument, Located resolved, String at, List<String> violations) {
        Object branch = matches(value, argument, resolved, at)
                ? resolved.node().get("then")
                : resolved.node().get("else");
        if (branch != null) {
            validate(value, new Located(mapping(branch, at), resolved.file()), at, violations);
        }
    }

    private void validateOneOf(
            JsonNode value, @Nullable Object argument, Located resolved, String at, List<String> violations) {
        long matching = list(argument, at + " oneOf").stream()
                .filter(branch -> {
                    List<String> branchViolations = new ArrayList<>();
                    validate(value, new Located(mapping(branch, at), resolved.file()), at, branchViolations);
                    return branchViolations.isEmpty();
                })
                .count();
        if (matching != 1) {
            violations.add(at + " matches " + matching + " of the oneOf branches, not exactly one");
        }
    }

    /**
     * {@code additionalProperties: false} refuses a member {@code properties} does not declare; a schema-valued one
     * (a map, the {@code Links} of ADR-0019 D3) checks each such member against that schema.
     */
    private void validateAdditional(
            JsonNode value, @Nullable Object argument, Located resolved, String at, List<String> violations) {
        boolean closed = Boolean.FALSE.equals(argument);
        if (!closed && !isSchema(argument)) {
            throw new AssertionError(at + ": only additionalProperties: false or a schema is supported");
        }
        if (!value.isObject()) {
            return;
        }
        Set<String> declared = mapping(resolved.node().getOrDefault("properties", Map.of()), at)
                .keySet();
        for (String name : value.propertyNames()) {
            if (declared.contains(name)) {
                continue;
            }
            if (closed) {
                violations.add(at + " has the undeclared member '" + name + "'");
            } else {
                validate(
                        value.get(name),
                        new Located(mapping(argument, at + " additionalProperties"), resolved.file()),
                        at + "." + name,
                        violations);
            }
        }
    }

    /**
     * A schema-valued {@code additionalProperties}: a mapping that constrains something, with a keyword that is neither
     * an annotation nor an {@code x-} extension. {@code {}}, or a mapping of annotations only, admits all.
     */
    private static boolean isSchema(@Nullable Object argument) {
        return argument instanceof Map<?, ?> map
                && map.keySet().stream()
                        .map(String::valueOf)
                        .anyMatch(key -> !ANNOTATIONS.contains(key) && !key.startsWith("x-"));
    }

    /** The scalar and size constraints, which never descend into the value. */
    private static void constrain(JsonNode value, String key, Object argument, String at, List<String> violations) {
        switch (key) {
            case "type" -> {
                List<?> types = argument instanceof List<?> l ? l : List.of(argument);
                if (types.stream().noneMatch(t -> hasType(value, String.valueOf(t)))) {
                    violations.add(at + " is " + value.getNodeType() + ", not " + types);
                }
            }
            case "required" -> {
                for (Object name : list(argument, at + " required")) {
                    if (value.isObject() && !value.has(String.valueOf(name))) {
                        violations.add(at + " lacks the required member '" + name + "'");
                    }
                }
            }
            case "const" -> constant(value, argument, at, violations);
            case "enum" -> {
                if (list(argument, at + " enum").stream()
                        .noneMatch(v -> value.isString() && value.asString().equals(String.valueOf(v)))) {
                    violations.add(at + " is " + value + ", not one of " + argument);
                }
            }
            case "pattern" -> {
                if (value.isString()
                        && !Pattern.compile(String.valueOf(argument))
                                .matcher(value.asString())
                                .find()) {
                    violations.add(at + " '" + value.asString() + "' does not match " + argument);
                }
            }
            default -> bound(value, key, (Number) argument, at, violations);
        }
    }

    /** {@code const}, of a string: the value is that string. */
    private static void constant(JsonNode value, Object argument, String at, List<String> violations) {
        if (!(argument instanceof String expected)) {
            throw new AssertionError(at + ": only a string const is supported, not " + argument);
        }
        if (!value.isString() || !value.asString().equals(expected)) {
            violations.add(at + " is " + value + ", not " + expected);
        }
    }

    /** The length, size and range bounds. */
    private static void bound(JsonNode value, String key, Number limit, String at, List<String> violations) {
        if (key.equals("minLength") || key.equals("maxLength")) {
            lengthBound(value, key, limit, at, violations);
        } else {
            sizeOrRangeBound(value, key, limit, at, violations);
        }
    }

    /** {@code minLength} and {@code maxLength}, in code points; a value that is not a string passes. */
    private static void lengthBound(JsonNode value, String key, Number limit, String at, List<String> violations) {
        if (!value.isString()) {
            return;
        }
        int length = value.asString().codePointCount(0, value.asString().length());
        if (key.equals("minLength") && length < limit.intValue()) {
            violations.add(at + " is shorter than " + limit);
        } else if (key.equals("maxLength") && length > limit.intValue()) {
            violations.add(at + " is longer than " + limit);
        }
    }

    /** {@code minItems}, {@code maxItems}, {@code minimum} and {@code maximum}. */
    private static void sizeOrRangeBound(JsonNode value, String key, Number limit, String at, List<String> violations) {
        switch (key) {
            case "minItems" -> {
                if (value.isArray() && value.size() < limit.intValue()) {
                    violations.add(at + " holds fewer than " + limit + " items");
                }
            }
            case "maxItems" -> {
                if (value.isArray() && value.size() > limit.intValue()) {
                    violations.add(at + " holds more than " + limit + " items");
                }
            }
            case "minimum" -> {
                if (value.isNumber() && value.asDouble() < limit.doubleValue()) {
                    violations.add(at + " is below " + limit);
                }
            }
            case "maximum" -> {
                if (value.isNumber() && value.asDouble() > limit.doubleValue()) {
                    violations.add(at + " is above " + limit);
                }
            }
            default -> throw new AssertionError("the constraint '" + key + "' is not implemented");
        }
    }

    private static boolean hasType(JsonNode value, String type) {
        return switch (type) {
            case "object" -> value.isObject();
            case "array" -> value.isArray();
            case "string" -> value.isString();
            case "integer" -> value.isIntegralNumber();
            case "number" -> value.isNumber();
            case "boolean" -> value.isBoolean();
            case "null" -> value.isNull();
            default -> throw new AssertionError("unknown type '" + type + "'");
        };
    }

    /** Follows {@code $ref} chains; a reference names a whole file, relative to the file that holds it. */
    private Located resolve(Located located) {
        Located current = located;
        while (current.node().get("$ref") instanceof String ref) {
            if (current.node().size() != 1) {
                throw new AssertionError(current.file() + ": a $ref with sibling keywords is not supported");
            }
            if (ref.contains("#")) {
                throw new AssertionError(current.file() + ": the fragment reference '" + ref + "' is not supported");
            }
            String file = URI.create(current.file()).resolve(ref).normalize().toString();
            current = new Located(document(file), file);
        }
        return current;
    }

    private Map<String, Object> document(String resource) {
        return documents.computeIfAbsent(resource, this::load);
    }

    private Map<String, Object> load(String resource) {
        Path file = root.resolve(resource);
        if (!Files.isRegularFile(file)) {
            throw new AssertionError("the contract file " + resource + " is not under " + root);
        }
        try {
            Object document = new Load(LoadSettings.builder().build()).loadFromString(Files.readString(file));
            return mapping(document, resource);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** A copy of a mapping whose keys are all strings, in document order. */
    private static Map<String, Object> mapping(@Nullable Object value, String what) {
        if (!(value instanceof Map<?, ?> map)) {
            throw new AssertionError(what + " is not a mapping");
        }
        Map<String, Object> copy = new LinkedHashMap<>();
        map.forEach((key, member) -> copy.put(String.valueOf(key), member));
        return copy;
    }

    private static List<?> list(@Nullable Object value, String what) {
        if (value instanceof List<?> items) {
            return items;
        }
        throw new AssertionError(what + " is not a list");
    }

    /** A node of a contract file and the classpath name of that file, against which its references resolve. */
    private record Located(Map<String, Object> node, String file) {}
}
