package ai.speckitty.charter.packs.infra.storage;

import ai.speckitty.charter.kernel.validation.ReasonCode;
import ai.speckitty.charter.packs.infra.storage.rules.StorageCodes;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

/**
 * Classifies a pack-relative file path against the bundled {@code file-kinds.yaml}: the file is mapped to a kind (with
 * the schema that validates it, or none for a schema-less payload) and its {@link ContentForm}, excluded for a reviewed
 * reason, retired (a file of a layout the service no longer reads, refused by name, ADR-0044 decision 6), or not classified at
 * all. The {@code files} rules are consulted first, then the {@code exclusions}, then the {@code retired} rules, then the
 * {@code payloads}, and last the {@code ignored} fallback, which excludes what nothing else takes (#451). One precedence
 * departs from that order: a {@code retired} rule beats a {@code files} rule that also matches the file (an exclusion
 * that matches still wins), so a retired family is refused by name even where a files glob would take its file. A
 * top-level key the table does not define is refused when it loads, never ignored.
 *
 * <p>Globs match as written, but for letter-case variants (#645, #661): the same precedence also runs with the path
 * and the globs in lower case ({@link #classifyFolded}). When that run ends at an {@code exclusions} rule, the file is
 * excluded under that rule, whatever takes it as written, unless a {@code files} rule maps it as written; when it ends
 * at a {@code retired} rule, the file is refused under that rule wherever it stands, after the root case variants;
 * and when it ends at a {@code files} rule, the file is that kind over a payload, an exclusion or another
 * {@code files} rule that takes it as written. A file nothing takes as written that only a {@code files} or
 * {@code payloads} rule takes in lower case stays unclassified (Q1).
 * A root file that differs only in letter case from a root rule's file is refused by name ({@link CaseVariant}), and
 * the {@code ignored} fallback matches in any letter case but never takes a file the lower-cased run maps.
 *
 * <p>The rule's content form decides how the store holds the file. A table is refused when it loads if a {@code files}
 * rule declares a form other than {@code yaml} or {@code markdown} (its schema validates the parsed YAML document, or
 * the parsed Markdown model), a {@code markdown} rule's schema does not load, a {@code payloads} rule declares a form
 * other than {@code bytes} (the only form the store holds a schema-less file in), or a {@code bytes} rule names a kind
 * outside {@link #BYTES_KINDS}, the kinds the store holds a {@code bytes} file as.
 *
 * <p>A rule's {@code match} is a glob over the path relative to the directory that holds the pack directories, with
 * forward slashes. {@code *} matches within one path segment, {@code **}{@code /} matches zero or more whole
 * segments, and every other character is literal.
 */
final class PackFileKind {

    /** The table's classpath location, named in every failure to read it. */
    static final String RESOURCE = "packs/file-kinds.yaml";

    private static final String SCHEMA_DIR = "packs/schemas/";
    private static final String SCHEMA_SUFFIX = ".schema.json";

    private static final String MATCH = "match";
    private static final String CONTENT_FORM = "content_form";
    private static final Set<String> FILE_KEYS = Set.of(MATCH, "schema", CONTENT_FORM);
    private static final Set<String> EXCLUSION_KEYS = Set.of(MATCH, "reason");
    private static final Set<String> PAYLOAD_KEYS = Set.of(MATCH, "kind", CONTENT_FORM);
    private static final Set<String> RETIRED_KEYS = Set.of(MATCH, "reason");
    private static final String RETIRED = "retired";
    private static final String IGNORED = "ignored";
    private static final Set<String> IGNORED_KEYS = Set.of(MATCH, "reason");

    /** A rule that names one file at the pack root: {@code *}{@code /<name>}, the name with no wildcard or slash. */
    private static final Pattern ROOT_FILE = Pattern.compile("\\*/([^*/]+)");

    private static final String PAYLOADS = "payloads";

    /** The table's top-level keys; any other is refused when the table loads (#194). */
    private static final Set<String> TOP_LEVEL_KEYS =
            Set.of("node_kinds", "artifact_kinds", "fragment_kinds", "files", "exclusions", PAYLOADS, RETIRED, IGNORED);

    /**
     * The content forms the table admits. A rule naming another form fails when the table loads (C-004). Admitting a
     * form is one entry here plus its codec; holding it also takes the store's read and write path, the digest and
     * validate mode, each an exhaustive switch over {@link ContentForm}. {@code markdown} is admitted and classified,
     * and the store reads it as a bound kind's companion (a toolguide's guide, #194) or as the pack document
     * ({@code README.md}, #260); any other file of it fails loudly ({@code PackFileSet.notStored}) until the rule that
     * adds it wires its own store path.
     */
    private static final Set<ContentForm> BUILT_FORMS =
            EnumSet.of(ContentForm.YAML, ContentForm.MARKDOWN, ContentForm.BYTES);

    /** The {@code payloads} rule kind of an asset file. */
    static final String ASSET_PAYLOAD = "asset-payload";

    /** The {@code payloads} rule kind of a template, the {@code template} artifact kind's token. */
    static final String TEMPLATE = "template";

    /**
     * The kinds the store holds a {@code bytes} file as: an asset file or a template. A {@code bytes} rule of any other
     * kind fails when the table loads; a new one is one entry here plus where the store holds it.
     */
    static final Set<String> BYTES_KINDS = Set.of(ASSET_PAYLOAD, TEMPLATE);

    /** The most paths {@link #memo} holds; when it is full it is cleared and fills again, so it cannot grow unbounded. */
    static final int MEMO_LIMIT = 65_536;

    private static final PackFileKind BUNDLED = load();

    /** The outcome of classifying one path. */
    sealed interface Classification permits Mapped, Excluded, RefusedByName, Unclassified {}

    /**
     * A file of a known kind.
     *
     * @param kind for a {@code files} rule the schema's kind name, as {@link PackSchemas#validate} takes it; for a
     *     {@code payloads} rule the rule's {@code kind}
     * @param schema the classpath location of the schema document; empty for a payload, which has no schema
     * @param contentForm how the file is read, held, written and compared
     */
    record Mapped(String kind, Optional<String> schema, ContentForm contentForm) implements Classification {}

    /**
     * A file that is not pack content or has no schema, for a reviewed reason: a file an {@code exclusions} rule names,
     * or Markdown that only the {@code ignored} fallback takes. It is not held, not served, not digested and not
     * refused (#451).
     *
     * @param exclusionClass the rule's {@code match} glob, which names the class of files it covers
     * @param reason why the class is not pack content
     */
    record Excluded(String exclusionClass, String reason) implements Classification {}

    /**
     * A file the load and validate mode refuse by name, never read: a {@link Retired} file or a {@link CaseVariant}. The
     * gate reports it in its own bucket, under its rule's glob, and the fingerprint digests it, so a stale file cannot
     * hide.
     */
    sealed interface RefusedByName extends Classification permits Retired, CaseVariant {
        /**
         * The rule it is refused under.
         *
         * @return the rule's glob
         */
        String match();

        /**
         * Why it is refused, for the violation's detail.
         *
         * @return the reason
         */
        String reason();

        /**
         * The violation code it is refused under.
         *
         * @return the code
         */
        ReasonCode code();
    }

    /**
     * A file of a retired family (ADR-0044 decision 6), refused as {@code retired}.
     *
     * @param match the {@code retired} rule's glob, which names the family
     * @param reason why the family is retired
     */
    record Retired(String match, String reason) implements RefusedByName {
        @Override
        public ReasonCode code() {
            return StorageCodes.RETIRED;
        }
    }

    /**
     * A root file that differs only in letter case from a root-anchored {@code files} or {@code retired} rule's file
     * ({@code Pack.yaml}, {@code Readme.md}), refused by name under that rule as {@code case_variant} (ADR-0073 decision
     * 3, FR-022, #624).
     *
     * @param match the root rule's glob
     * @param reason which file it differs from
     */
    record CaseVariant(String match, String reason) implements RefusedByName {
        @Override
        public ReasonCode code() {
            return StorageCodes.CASE_VARIANT;
        }
    }

    /** A file that no rule covers. */
    enum Unclassified implements Classification {
        /** The only value. */
        INSTANCE
    }

    /**
     * A {@code files} rule.
     *
     * @param match the glob
     * @param schema the schema kind it maps to
     * @param contentForm the declared content form; {@link ContentForm#YAML} when the rule names none
     */
    record FileRule(String match, String schema, ContentForm contentForm) {}

    /**
     * An {@code exclusions} rule.
     *
     * @param match the glob
     * @param reason the reviewable reason
     */
    record ExclusionRule(String match, String reason) {}

    /**
     * A {@code payloads} rule: files with no schema, consulted only when no {@code files} or {@code exclusions} rule
     * matches.
     *
     * @param match the glob
     * @param kind the kind the file is mapped to
     * @param contentForm the declared content form
     */
    record PayloadRule(String match, String kind, ContentForm contentForm) {}

    /**
     * A {@code retired} rule: a family of files the service no longer reads, refused by name.
     *
     * @param match the glob
     * @param reason why the family is retired
     */
    record RetiredRule(String match, String reason) {}

    /**
     * An {@code ignored} rule: the fallback for a file no other rule and no companion claim takes (#451).
     *
     * @param match the glob, matched without regard to letter case
     * @param reason the reviewable reason, which a registration reports for each file it does not hold
     */
    record IgnoredRule(String match, String reason) {}

    /**
     * A rule's glob, compiled as written and case-folded.
     *
     * @param match the glob as the table writes it
     * @param pattern the glob, matched as written
     * @param folded the glob in lower case ({@link Locale#ROOT}), matched against a path folded the same way
     */
    private record Compiled(String match, Pattern pattern, Pattern folded) {
        /**
         * Compiles a glob both ways.
         *
         * @param match the glob as the table writes it
         */
        Compiled(String match) {
            this(match, glob(match), glob(match.toLowerCase(Locale.ROOT)));
        }
    }

    private final String schemaDir;
    private final List<String> nodeKinds;
    private final Map<String, String> fragmentKinds;
    private final List<FileRule> fileRules;
    private final List<ExclusionRule> exclusionRules;
    private final List<PayloadRule> payloadRules;
    private final List<RetiredRule> retiredRules;
    private final List<IgnoredRule> ignoredRules;
    private final List<Pattern> ignoredPatterns;
    private final List<Compiled> compiled;
    private final List<Compiled> payloadsCompiled;

    /**
     * The classifications already worked out, by path. A classification depends only on the path and this immutable
     * table, never on a file's content, so a remembered one can never be stale: a changed file keeps its path and is
     * still re-read and re-digested by every caller. The verified read classifies every configured pack file twice
     * per request (J5), so remembering saves the regex run that dominated a read. Bounded by {@link #MEMO_LIMIT}; the
     * paths of staging and aside copies (a first segment that starts with a dot) are never remembered.
     */
    private final Map<String, Classification> memo = new ConcurrentHashMap<>();

    /**
     * A table read from the text of a {@code file-kinds.yaml}, which the tests use to classify with a changed copy.
     *
     * @param yaml the table's YAML text
     * @throws IllegalStateException when the text is not a well-formed table
     */
    PackFileKind(String yaml) {
        this(yaml, SCHEMA_DIR);
    }

    /**
     * A table read from the text of a {@code file-kinds.yaml} whose schemas live in {@code schemaDir}, which the tests
     * use to classify with a rule whose structure schema is a test fixture.
     *
     * @param yaml the table's YAML text
     * @param schemaDir the classpath directory (with a trailing slash) that holds {@code <schema>.schema.json}
     * @throws IllegalStateException when the text is not a well-formed table, or a {@code markdown} rule's schema does
     *     not load
     */
    PackFileKind(String yaml, String schemaDir) {
        this(parse(yaml), schemaDir);
    }

    private PackFileKind(Table table, String schemaDir) {
        requireLoadableStructureSchemas(table.fileRules(), schemaDir);
        this.schemaDir = schemaDir;
        this.nodeKinds = List.copyOf(table.nodeKinds());
        this.fragmentKinds = Map.copyOf(table.fragmentKinds());
        this.fileRules = List.copyOf(table.fileRules());
        this.exclusionRules = List.copyOf(table.exclusionRules());
        this.payloadRules = List.copyOf(table.payloadRules());
        this.retiredRules = List.copyOf(table.retiredRules());
        this.ignoredRules = List.copyOf(table.ignoredRules());
        // The fallback matches in any letter case; the other sections match as written (and, for a companion, folded).
        this.ignoredPatterns = ignoredRules.stream()
                .map(r -> glob(r.match(), Pattern.CASE_INSENSITIVE))
                .toList();
        List<Compiled> all = new ArrayList<>();
        fileRules.forEach(r -> all.add(new Compiled(r.match())));
        exclusionRules.forEach(r -> all.add(new Compiled(r.match())));
        retiredRules.forEach(r -> all.add(new Compiled(r.match())));
        this.compiled = List.copyOf(all);
        this.payloadsCompiled =
                payloadRules.stream().map(r -> new Compiled(r.match())).toList();
    }

    private record Table(
            List<String> nodeKinds,
            Map<String, String> fragmentKinds,
            List<FileRule> fileRules,
            List<ExclusionRule> exclusionRules,
            List<PayloadRule> payloadRules,
            List<RetiredRule> retiredRules,
            List<IgnoredRule> ignoredRules) {}

    /** The table bundled with this adapter, read once. */
    static PackFileKind bundled() {
        return BUNDLED;
    }

    /** The service's DRG node kind tokens, in schema order. */
    List<String> nodeKinds() {
        return nodeKinds;
    }

    /** The fragment node kind plurals, each mapped to its node kind. */
    Map<String, String> fragmentKinds() {
        return fragmentKinds;
    }

    /** The rules that map a file to a schema, in table order. */
    List<FileRule> fileRules() {
        return fileRules;
    }

    /** The reviewed exclusions, in table order. */
    List<ExclusionRule> exclusionRules() {
        return exclusionRules;
    }

    /** The rules for files with no schema, in table order. */
    List<PayloadRule> payloadRules() {
        return payloadRules;
    }

    /** The retired families, in table order (#194, ADR-0044 decision 6). */
    List<RetiredRule> retiredRules() {
        return retiredRules;
    }

    /** The fallback rules, in table order (#451). They are not among {@link #matchingRules}. */
    List<IgnoredRule> ignoredRules() {
        return ignoredRules;
    }

    /**
     * Every {@code files}, {@code exclusions} or {@code retired} rule glob that matches {@code path}; the table
     * promises at most one, but for the overlaps its header names: one README of an exclusion and a retired rule, and
     * the retired graph fragment of a retired rule and the graph documents' {@code files} rule.
     * The payload rules and the {@code ignored} fallback are left out: they overlap the other two by design (a sidecar under {@code assets/} matches a
     * {@code files} rule and a payload rule), and only the first match counts.
     */
    List<String> matchingRules(String path) {
        return matching(compiled, path);
    }

    /**
     * {@link #matchingRules} with the path and the globs case-folded, as {@link #classifyFolded} matches.
     *
     * @param path the path relative to the directory that holds the pack directories, with forward slashes
     * @return the matching {@code files}, {@code exclusions} or {@code retired} rule globs, as the table writes them
     */
    List<String> matchingRulesFolded(String path) {
        String folded = path.toLowerCase(Locale.ROOT);
        return compiled.stream()
                .filter(c -> c.folded().matcher(folded).matches())
                .map(Compiled::match)
                .toList();
    }

    /** Every {@code payloads} rule glob that matches {@code path}; the table promises at most one. */
    List<String> matchingPayloadRules(String path) {
        return matching(payloadsCompiled, path);
    }

    private static List<String> matching(List<Compiled> rules, String path) {
        return rules.stream()
                .filter(c -> c.pattern().matcher(path).matches())
                .map(Compiled::match)
                .toList();
    }

    /**
     * Classifies a pack-relative path.
     *
     * @param path the path relative to the directory that holds the pack directories, with forward slashes
     * @return how the path is handled
     */
    Classification classify(String path) {
        Classification known = memo.get(path);
        if (known != null) {
            return known;
        }
        Classification classification = classifyAfresh(path);
        // A staging or aside copy sits in a directory whose name starts with a dot and is never classified again.
        if (!path.startsWith(".")) {
            if (memo.size() >= MEMO_LIMIT) {
                memo.clear(); // a full memo starts over, so a pack configured later is remembered too
            }
            memo.putIfAbsent(path, classification);
        }
        return classification;
    }

    /** Classifies {@code path} without the memo: the precedence {@link #classify(String)} documents. */
    private Classification classifyAfresh(String path) {
        Classification exact = classify(path, Compiled::pattern);
        // A letter-case variant (#661; operator rulings 2026-11-25 and 2026-11-26): the same precedence, run with the
        // path and the globs in lower case, decides where it reaches another rule. An exclusion takes its file in any
        // letter case, a retired rule its family wherever it stands, and a files rule its kind over a payload, an
        // exclusion or another files rule that takes the path as written. A path nothing takes as written that only a
        // files or payloads rule takes in lower case stays unclassified (Q1), and a root case variant keeps its own
        // code (#624).
        Classification folded = classifyFolded(path);
        if (exact instanceof Excluded) {
            return isFileKind(folded) ? folded : exact;
        }
        if (isFileKind(exact)) {
            return folded instanceof Retired || isFileKind(folded) ? folded : exact;
        }
        if (folded instanceof Excluded || (isPayload(exact) && !isPayload(folded))) {
            return folded;
        }
        if (!(exact instanceof Unclassified)) {
            return exact;
        }
        // A case variant of a ruled root file is refused by name; only then is the fallback consulted (FR-022).
        Optional<Classification> variant = caseVariant(path);
        if (variant.isPresent()) {
            return variant.get();
        }
        return folded instanceof Retired ? folded : ignored(path, folded).orElse(exact);
    }

    /** Whether {@code classification} is a {@code files} rule's: mapped with the schema that validates it. */
    private static boolean isFileKind(Classification classification) {
        return classification instanceof Mapped mapped && mapped.schema().isPresent();
    }

    /** Whether {@code classification} is a payload's: mapped with no schema (#193, ADR-0040). */
    private static boolean isPayload(Classification classification) {
        return classification instanceof Mapped mapped && mapped.schema().isEmpty();
    }

    /**
     * The first {@code ignored} rule that matches {@code path}, as the file's exclusion; empty when none does, and
     * empty when {@code folded}, the path's lower-cased classification ({@link #classifyFolded}), maps it
     * ({@code toolguides/a.guide.MD}): such a file stays unclassified, so it is not held and warned about as
     * {@code file_not_held} (Q1), never swept up by the fallback. A path the lower-cased run excludes or retires never
     * gets here: {@link #classify} excludes or refuses it under that rule.
     */
    private Optional<Classification> ignored(String path, Classification folded) {
        if (!(folded instanceof Unclassified)) {
            return Optional.empty();
        }
        for (int i = 0; i < ignoredPatterns.size(); i++) {
            if (ignoredPatterns.get(i).matcher(path).matches()) {
                IgnoredRule rule = ignoredRules.get(i);
                return Optional.of(new Excluded(rule.match(), rule.reason()));
            }
        }
        return Optional.empty();
    }

    /**
     * A root file that differs only in letter case from a root-anchored {@code files} or {@code retired} rule's file
     * ({@code Readme.md}, {@code Pack.md}, {@code PROVENANCE.MD}, FR-022), as a {@link CaseVariant} refusal naming that
     * rule. Exact classification is case-sensitive, so such a file would otherwise be unclassified: on a
     * case-insensitive file system it is the rule's file under another name, and it is refused rather than guessed at.
     * It is a property of classification, so the load, validate mode, registration, the digest and the census treat it
     * as they treat any retired file. Payload rules are not consulted: a folded {@code Assets/x} is not an asset.
     */
    private Optional<Classification> caseVariant(String path) {
        String folded = path.toLowerCase(Locale.ROOT);
        // `compiled` is the files rules, then the exclusions, then the retired rules; the exclusions are skipped.
        int exclusionsStart = fileRules.size();
        int retiredStart = exclusionsStart + exclusionRules.size();
        int retiredEnd = retiredStart + retiredRules.size();
        for (int i = 0; i < retiredEnd; i++) {
            if (i >= exclusionsStart && i < retiredStart) {
                continue;
            }
            Compiled rule = compiled.get(i);
            Matcher root = ROOT_FILE.matcher(rule.match());
            if (root.matches() && rule.folded().matcher(folded).matches()) {
                return Optional.of(
                        new CaseVariant(rule.match(), "differs only in letter case from '" + root.group(1) + "'"));
            }
        }
        return Optional.empty();
    }

    /**
     * Classifies a path case-folded: the path and every rule's glob in lower case ({@link Locale#ROOT}), the fold the
     * write's claim check applies to a written path ({@code Companions.Inside#claim}). It is how a companion's path is
     * classified (#272, ADR-0039 decision 3): on a case-insensitive file system {@code README.MD} is {@code README.md}, so
     * a rule owns every spelling of its file. A real file is classified as written, and in lower case where the class
     * Javadoc's letter-case paragraph says ({@link #classify}, #661). The {@code ignored} fallback is not consulted: a
     * file only the fallback matches is claimable by a companion (#451).
     *
     * @param path the path relative to the directory that holds the pack directories, with forward slashes
     * @return how the path would be handled in any letter case
     */
    Classification classifyFolded(String path) {
        return classify(path.toLowerCase(Locale.ROOT), Compiled::folded);
    }

    private Classification classify(String path, Function<Compiled, Pattern> glob) {
        // `compiled` holds the files rules, then the exclusions, then the retired rules, each compiled once when the
        // table was built. The files rules are consulted first, then the exclusions, then the retired rules, but for
        // one precedence: a retired rule beats a files rule, so a retired family whose files a files rule's glob also
        // takes (the folded step contracts' graph fragment is a *.graph.yaml) is refused by name. An exclusion still
        // beats a retired rule (the README directly in the old built-in missions/mission-steps/).
        int exclusionsStart = fileRules.size();
        int retiredStart = exclusionsStart + exclusionRules.size();
        int matched = firstMatch(path, glob, 0, compiled.size());
        if (matched >= 0 && matched < exclusionsStart) {
            int retired = firstMatch(path, glob, retiredStart, compiled.size());
            if (retired >= 0 && firstMatch(path, glob, exclusionsStart, retiredStart) < 0) {
                return ruleAt(retired);
            }
        }
        if (matched >= 0) {
            return ruleAt(matched);
        }
        for (int i = 0; i < payloadsCompiled.size(); i++) {
            if (glob.apply(payloadsCompiled.get(i)).matcher(path).matches()) {
                PayloadRule rule = payloadRules.get(i);
                return new Mapped(rule.kind(), Optional.empty(), rule.contentForm());
            }
        }
        return Unclassified.INSTANCE;
    }

    /** The index of the first rule of {@link #compiled} in [from, to) that matches the path; -1 when none does. */
    private int firstMatch(String path, Function<Compiled, Pattern> glob, int from, int to) {
        for (int i = from; i < to; i++) {
            if (glob.apply(compiled.get(i)).matcher(path).matches()) {
                return i;
            }
        }
        return -1;
    }

    /** The classification of the {@code i}th rule of {@link #compiled}. */
    private Classification ruleAt(int i) {
        if (i < fileRules.size()) {
            FileRule rule = fileRules.get(i);
            return new Mapped(
                    rule.schema(), Optional.of(schemaDir + rule.schema() + SCHEMA_SUFFIX), rule.contentForm());
        }
        int exclusion = i - fileRules.size();
        if (exclusion < exclusionRules.size()) {
            ExclusionRule rule = exclusionRules.get(exclusion);
            return new Excluded(rule.match(), rule.reason());
        }
        RetiredRule rule = retiredRules.get(exclusion - exclusionRules.size());
        return new Retired(rule.match(), rule.reason());
    }

    private static Pattern glob(String match) {
        return glob(match, 0);
    }

    /**
     * Compiles a rule glob with {@code flags}: the one path that compiles a glob, so the regex guard judges it once.
     *
     * @param match the glob
     * @param flags the {@link Pattern} flags to compile with, such as {@link Pattern#CASE_INSENSITIVE}
     * @return the compiled pattern
     */
    private static Pattern glob(String match, int flags) {
        StringBuilder regex = new StringBuilder();
        int i = 0;
        while (i < match.length()) {
            if (match.startsWith("**/", i)) {
                regex.append("(?:.+/)?");
                i += 3;
            } else if (match.charAt(i) == '*') {
                regex.append("[^/]*");
                i++;
            } else {
                int next = i;
                while (next < match.length() && match.charAt(next) != '*') {
                    next++;
                }
                regex.append(Pattern.quote(match.substring(i, next)));
                i = next;
            }
        }
        return Pattern.compile(regex.toString(), flags);
    }

    private static PackFileKind load() {
        return new PackFileKind(readResource());
    }

    private static Table parse(String yaml) {
        Object root = Yaml.load(yaml);
        Map<String, Object> table = map(root, RESOURCE);
        for (String key : table.keySet()) {
            if (!TOP_LEVEL_KEYS.contains(key)) {
                throw new IllegalStateException(
                        RESOURCE + ": the unknown top-level key '" + key + "'; the table takes only "
                                + TOP_LEVEL_KEYS.stream().sorted().toList());
            }
        }
        List<String> nodeKinds = strings(table.get("node_kinds"), "node_kinds");
        Map<String, String> fragments = new LinkedHashMap<>();
        map(table.get("fragment_kinds"), "fragment_kinds").forEach((k, v) -> fragments.put(k, String.valueOf(v)));
        List<FileRule> files = new ArrayList<>();
        for (Object entry : list(table.get("files"), "files")) {
            Map<String, Object> rule = rule(entry, "files", FILE_KEYS);
            ContentForm form = rule.containsKey(CONTENT_FORM) ? contentForm(rule) : ContentForm.YAML;
            if (form == ContentForm.BYTES) {
                // A schema validates a parsed document: a YAML tree, or the model of a Markdown document.
                throw new IllegalStateException(RESOURCE + ": the files rule for '" + string(rule, MATCH)
                        + "' declares content_form '" + form.token()
                        + "'; a files rule has a schema and its files are yaml or markdown");
            }
            files.add(new FileRule(string(rule, MATCH), string(rule, "schema"), form));
        }
        List<ExclusionRule> exclusions = new ArrayList<>();
        for (Object entry : list(table.get("exclusions"), "exclusions")) {
            Map<String, Object> rule = rule(entry, "exclusions", EXCLUSION_KEYS);
            exclusions.add(new ExclusionRule(string(rule, MATCH), string(rule, "reason")));
        }
        return new Table(nodeKinds, fragments, files, exclusions, payloads(table), retired(table), ignored(table));
    }

    /** The optional {@code payloads} section: a table without schema-less files has none. */
    private static List<PayloadRule> payloads(Map<String, Object> table) {
        List<PayloadRule> payloads = new ArrayList<>();
        for (Object entry : section(table, PAYLOADS)) {
            Map<String, Object> rule = rule(entry, PAYLOADS, PAYLOAD_KEYS);
            ContentForm form = contentForm(rule);
            String kind = string(rule, "kind");
            if (form != ContentForm.BYTES) {
                // A schema-less file is held only as bytes; any other form would be held nowhere, a silent drop.
                throw new IllegalStateException(RESOURCE + ": the payloads rule for '" + string(rule, MATCH)
                        + "' declares content_form '" + form.token()
                        + "'; a payloads rule has no schema and its files are bytes");
            }
            if (!BYTES_KINDS.contains(kind)) {
                throw new IllegalStateException(RESOURCE + ": the payloads rule for '" + string(rule, MATCH)
                        + "' declares content_form 'bytes' for kind '" + kind
                        + "', which the store does not hold; a bytes file is one of "
                        + BYTES_KINDS.stream().sorted().toList());
            }
            payloads.add(new PayloadRule(string(rule, MATCH), kind, form));
        }
        return payloads;
    }

    /**
     * The optional {@code retired} section (ADR-0044 decision 6): each rule a {@code match} and a {@code reason}, both required.
     * A table without retired families has none.
     */
    private static List<RetiredRule> retired(Map<String, Object> table) {
        List<RetiredRule> retired = new ArrayList<>();
        for (Object entry : section(table, RETIRED)) {
            Map<String, Object> rule = rule(entry, RETIRED, RETIRED_KEYS);
            retired.add(new RetiredRule(string(rule, MATCH), string(rule, "reason")));
        }
        return retired;
    }

    /**
     * The optional {@code ignored} section (#451): each rule a {@code match} and a {@code reason}, both required. A
     * table without a fallback has none.
     */
    private static List<IgnoredRule> ignored(Map<String, Object> table) {
        List<IgnoredRule> ignored = new ArrayList<>();
        for (Object entry : section(table, IGNORED)) {
            Map<String, Object> rule = rule(entry, IGNORED, IGNORED_KEYS);
            ignored.add(new IgnoredRule(string(rule, MATCH), string(rule, "reason")));
        }
        return ignored;
    }

    /** The entries of an optional list section; none when the table leaves it out. */
    private static List<?> section(Map<String, Object> table, String name) {
        Object section = table.get(name);
        return section == null ? List.of() : list(section, name);
    }

    /**
     * A {@code markdown} rule's schema validates the parsed model, so it must load as strictly as every bundled schema
     * ({@link PackSchemas}: standard 2020-12 keywords only, offline); one that does not is refused when the table
     * loads, naming the rule, instead of when the first file is validated.
     */
    private static void requireLoadableStructureSchemas(List<FileRule> rules, String schemaDir) {
        for (FileRule rule : rules) {
            if (rule.contentForm() != ContentForm.MARKDOWN) {
                continue;
            }
            try {
                new PackSchemas(schemaDir, List.of(rule.schema()));
            } catch (RuntimeException notLoadable) {
                throw new IllegalStateException(
                        RESOURCE + ": the files rule for '" + rule.match() + "' declares content_form 'markdown' with"
                                + " schema '" + rule.schema() + "', which does not load: " + notLoadable.getMessage(),
                        notLoadable);
            }
        }
    }

    /** A rule of {@code section}; a key the section does not define is refused, never ignored. */
    private static Map<String, Object> rule(Object entry, String section, Set<String> keys) {
        Map<String, Object> rule = map(entry, section);
        for (String key : rule.keySet()) {
            if (!keys.contains(key)) {
                throw new IllegalStateException(RESOURCE + ": a rule in " + section + " has the unknown key '" + key
                        + "'; it takes only " + keys.stream().sorted().toList());
            }
        }
        return rule;
    }

    /** The rule's {@code content_form}; a form the store does not build yet is refused when the table loads. */
    private static ContentForm contentForm(Map<String, Object> rule) {
        ContentForm form = ContentForm.fromToken(string(rule, CONTENT_FORM));
        if (!BUILT_FORMS.contains(form)) {
            throw new IllegalStateException(RESOURCE + ": content_form '" + form.token()
                    + "' is declared but not built yet (the mission that first needs it builds it); the rule for '"
                    + string(rule, MATCH)
                    + "' cannot be read");
        }
        return form;
    }

    private static String readResource() {
        try (InputStream in = PackFileKind.class.getClassLoader().getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("The bundled " + RESOURCE + " is missing from the classpath");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(@Nullable Object value, String where) {
        if (value instanceof Map<?, ?> m) {
            return (Map<String, Object>) m;
        }
        throw new IllegalStateException(RESOURCE + ": " + where + " must be a mapping");
    }

    private static List<?> list(@Nullable Object value, String where) {
        if (value instanceof List<?> l) {
            return l;
        }
        throw new IllegalStateException(RESOURCE + ": " + where + " must be a list");
    }

    private static List<String> strings(@Nullable Object value, String where) {
        return list(value, where).stream().map(String::valueOf).toList();
    }

    private static String string(Map<String, Object> rule, String key) {
        Object value = rule.get(key);
        if (value instanceof String s && !s.isBlank()) {
            return s.strip();
        }
        throw new IllegalStateException(RESOURCE + ": every rule needs a non-blank '" + key + "'");
    }
}
