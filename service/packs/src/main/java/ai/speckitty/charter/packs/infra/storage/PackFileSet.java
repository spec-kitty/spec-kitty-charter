package ai.speckitty.charter.packs.infra.storage;

import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.metering.WorkMeter;
import ai.speckitty.charter.packs.domain.PackContents.FileRead;
import ai.speckitty.charter.packs.infra.storage.rules.LinkRules;
import ai.speckitty.charter.packs.infra.storage.rules.ManifestRules;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystemException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.SequencedMap;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

/**
 * The single declaration of which files of a pack the service loads and which it digests. The store reads the files of
 * each kind bound in {@link KindBindings}, the asset files and the templates; the source fingerprint digests {@code
 * pack.yaml}, every file of every bound kind, each followed by the companions it names (ADR-0039), the declared graph
 * inputs (the root {@code *.graph.yaml} shards and {@code drg/fragment.yaml}), then the asset files, then the
 * templates, then the presets, the pack document ({@code README.md}), the manifest and the mutability policy (the
 * pack-level tail, ADR-0042, ADR-0063), then the retired files (ADR-0044 decision 6). Both take their list from here, so a file the service loads cannot
 * escape the fingerprint. Binding a kind is all it takes for the digest to cover it. The asset files, templates,
 * presets, pack document and retired files come last, so a pack that
 * holds none keeps its exact digest list.
 *
 * <p>A pack file's kind is the {@link PackFileKind} classification of {@code <pack directory name>/<relative path>}:
 * the rule's content form decides the store. A file of the {@code bytes} form is held by its rule's kind: an
 * {@value #ASSET_PAYLOAD} file is an asset file (under {@code assets/}), a {@code template} file a template (under the
 * top-level {@code templates/}); the table admits no {@code bytes} rule of another kind ({@link PackFileKind}). A file
 * of the {@code yaml} form, the default of a {@code files} rule, is a file of its schema's bound kind. A file of the
 * {@code markdown} form is a bound kind's companion (a toolguide's guide, #194), which its artifact holds, or the pack
 * document ({@code README.md}, #260); no store path reads any other. The walk is
 * the store's: {@link Files#walkFileTree} from the root's real path (a root configured through a link is entered, #174;
 * hidden directories are entered, a directory link below the root is not followed, an entry that vanishes mid-walk is
 * not listed), every regular file that is not itself a link classified once, in {@link String} order. A link below the
 * root, to a file, a directory or nothing, is never read through (D6): the walk lists it apart, and the storage rules
 * refuse it ({@code pack_entry_linked}). A special file (a FIFO, a socket, a device) is never opened (R-ad): the walk
 * lists it apart too, and the storage rules refuse it ({@code unreadable}). Every entry point normalizes the directory
 * first, so a configured root such as {@code packs/foo/.} classifies like the store's own normalized directory.
 */
final class PackFileSet {

    /** The pack descriptor's file name. */
    static final String PACK_YAML = "pack.yaml";

    /** The pack manifest's pack-relative path (ADR-0042). */
    static final String MANIFEST = ManifestRules.FILE;

    /** The DRG fragment's pack-relative path. */
    static final String FRAGMENT = "drg/fragment.yaml";

    /** Reads an artifact's file to name its companions; see {@link #companions}. */
    private static final SerializationStrategy COMPANION_READER = new YamlSerializationStrategy();

    /** The directory that holds a pack's asset sidecars and asset files, with its trailing slash. */
    static final String ASSETS = "assets/";

    /** The pack's top-level template directory, with its trailing slash. */
    static final String TEMPLATES = "templates/";

    /** A mission type's template file: {@code missions/<type>/templates/<path>} (ADR-0044). */
    private static final Pattern MISSION_TEMPLATE = Pattern.compile("missions/([^/]+)/templates/(.+)");

    /**
     * The id of a template file: the path under the pack's top-level {@code templates/}, or {@code <type>/<path>} for
     * a mission type's template, the id the CRG's {@code template:} URNs already use (ADR-0044).
     *
     * @param file the template's pack-relative path
     * @return its id
     * @throws IllegalArgumentException when the file is under neither templates directory
     */
    static String templateId(String file) {
        Matcher mission = MISSION_TEMPLATE.matcher(file);
        if (mission.matches()) {
            return mission.group(1) + "/" + mission.group(2);
        }
        if (!file.startsWith(TEMPLATES)) {
            throw new IllegalArgumentException("no template file: " + file);
        }
        return file.substring(TEMPLATES.length());
    }

    /** The {@code payloads} rule kind of an asset file. */
    static final String ASSET_PAYLOAD = PackFileKind.ASSET_PAYLOAD;

    /**
     * One walk of a pack: the files of every bound kind, the asset files and the templates, each list in
     * {@link String} order of the pack-relative, {@code /}-separated path.
     *
     * @param byKind the files of each bound kind; a kind with none may be absent
     * @param assetFiles the asset files, pack-relative (they start with {@code assets/})
     * @param templates the templates, pack-relative (under {@code templates/} or a mission type's
     *     {@code missions/<type>/templates/}, ADR-0044)
     * @param presets the activation presets, pack-relative ({@code presets/<stem>.yaml})
     * @param document the pack document, {@code README.md}, when the pack has one
     * @param refused the files refused by name, each with its classification: a file of a retired family (ADR-0044
     *     decision 6) or a root case variant (ADR-0073 decision 3), which the load and validate mode refuse under its
     *     {@linkplain PackFileKind.RefusedByName#code() code}
     */
    record Listing(
            Map<ArtifactKind, List<String>> byKind,
            List<String> assetFiles,
            List<String> templates,
            List<String> presets,
            Optional<String> document,
            SequencedMap<String, PackFileKind.RefusedByName> refused) {
        /**
         * Copies the collections.
         *
         * @param byKind the files of each bound kind
         * @param assetFiles the asset files
         * @param templates the templates
         * @param presets the presets
         * @param document the pack document, if any
         * @param refused the files refused by name, path to classification
         */
        Listing {
            Map<ArtifactKind, List<String>> copy = new EnumMap<>(ArtifactKind.class);
            byKind.forEach((kind, files) -> copy.put(kind, List.copyOf(files)));
            byKind = Collections.unmodifiableMap(copy);
            assetFiles = List.copyOf(assetFiles);
            templates = List.copyOf(templates);
            presets = List.copyOf(presets);
            Objects.requireNonNull(document, "document");
            refused = Collections.unmodifiableSequencedMap(new LinkedHashMap<>(refused));
        }

        /**
         * The files of one kind.
         *
         * @param kind the kind
         * @return the pack-relative paths, in {@link String} order
         */
        List<String> files(ArtifactKind kind) {
            return byKind.getOrDefault(kind, List.of());
        }
    }

    private PackFileSet() {}

    /**
     * Walks a pack once.
     *
     * @param packDir the pack directory
     * @return the files of every bound kind, the asset files and the templates
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal with {@code PACK_UNREADABLE} when the directory cannot
     *     be listed
     */
    static Listing listing(Path packDir) {
        return listing(packDir, PackFileKind.bundled());
    }

    /**
     * Walks a pack once, classifying with {@code table} in place of the bundled one: the store's read passes the table of
     * its companion rules, and a table of a test's own shows that a rule's content form, not its path or kind token
     * alone, decides where a file is held.
     *
     * @param packDir the pack directory
     * @param table the file-kind table
     * @return the files of every bound kind, the asset files and the templates
     */
    static Listing listing(Path packDir, PackFileKind table) {
        Path directory = normalized(packDir);
        return loaded(directory, nameOf(directory), table);
    }

    /**
     * {@link #listing(Path, PackFileKind)} over a walk already made of the same pack: the one read lists the tree once
     * (#554, T028).
     *
     * @param packDir the pack directory
     * @param table the file-kind table
     * @param walk the pack's walk
     * @return the files of every bound kind, the asset files and the templates
     */
    static Listing listing(Path packDir, PackFileKind table, Walk walk) {
        Path directory = normalized(packDir);
        return loaded(directory, table, walk.regular());
    }

    /**
     * {@link #digested(Path, PackFileKind)} over a walk already made of the same pack (#554, T028).
     *
     * @param packDir the pack directory
     * @param table the file-kind table
     * @param walk the pack's walk
     * @return the pack-relative paths, in digest order
     */
    static List<String> digested(Path packDir, PackFileKind table, Walk walk) {
        Path directory = normalized(packDir);
        return digested(
                directory,
                Set.copyOf(KindBindings.kinds()),
                nameOf(directory),
                loaded(directory, table, walk.regular()));
    }

    /**
     * What the source fingerprint takes from one pack, from one walk (#734): the files whose bytes it digests
     * ({@link #digested(Path, String)}), and the links and special files it names without reading. The composing read
     * refuses a pack that holds a link or a special file (D6, R-ad), so one that appears or goes must move the
     * fingerprint, or a read verified before it could be answered again after it. A pack that holds neither names
     * nothing, so its fingerprint is the one it always had (NFR-002).
     *
     * @param files the pack-relative files whose bytes are digested, in digest order
     * @param links the pack-relative links, in {@link String} order; never read through
     * @param special the pack-relative special files, in {@link String} order; never opened
     */
    record DigestInputs(List<String> files, List<String> links, List<String> special) {
        /**
         * Copies the lists.
         *
         * @param files the digested files
         * @param links the links
         * @param special the special files
         */
        DigestInputs {
            files = List.copyOf(files);
            links = List.copyOf(links);
            special = List.copyOf(special);
        }

        /**
         * Inputs of files alone, which a test's own file list digests as.
         *
         * @param files the digested files
         * @return the inputs, naming no link and no special file
         */
        static DigestInputs filesOnly(List<String> files) {
            return new DigestInputs(files, List.of(), List.of());
        }
    }

    /**
     * The source fingerprint's inputs of a pack, from one walk of it, as the store names it.
     *
     * @param packDir the pack directory
     * @param packName the pack's name, which a refusal to list it names
     * @return the digested files, the links and the special files
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal with {@code PACK_UNREADABLE} when the tree cannot be
     *     listed
     */
    static DigestInputs digestInputs(Path packDir, String packName) {
        Path directory = normalized(packDir);
        Walk walk = walk(directory, packName);
        List<String> files = digested(
                directory,
                Set.copyOf(KindBindings.kinds()),
                packName,
                loaded(directory, PackFileKind.bundled(), walk.regular()));
        return new DigestInputs(files, walk.links(), walk.special());
    }

    /**
     * One walk of a pack tree (#554, T028): every regular file that is not itself a link (the store's listing and the
     * census), every link, never followed (the census, which refuses it, D6), and every special file, never opened (the
     * census, which refuses it, R-ad), each pack-relative, {@code /}-separated and in {@link String} order. No surface
     * reads a file but through {@link #regular()}, so none reads through a link or opens a FIFO. Every tree walk of a
     * pack goes through here, each counted as a {@link StoreWork#TREE_WALK}.
     *
     * @param regular every regular file that is not itself a link
     * @param links every symbolic link, to a file, a directory or nothing
     * @param special every entry that is neither a regular file, a directory nor a link: a FIFO, a socket, a device
     */
    record Walk(List<String> regular, List<String> links, List<String> special) {
        /**
         * Copies the lists.
         *
         * @param regular the regular files
         * @param links the links
         * @param special the special files
         */
        Walk {
            regular = List.copyOf(regular);
            links = List.copyOf(links);
            special = List.copyOf(special);
        }

        /** A walk of nothing: a tree the read could not enter. */
        static final Walk NONE = new Walk(List.of(), List.of(), List.of());
    }

    /**
     * Walks a pack tree once, from the directory's real path, so a root configured through a link is entered (#174,
     * #284); a link below the root is listed as a link and never read through, a special file is listed as one and never
     * opened (R-ad), and an entry that vanishes while the tree is walked is skipped.
     *
     * @param directory the pack directory
     * @param packName the pack's name, which a refusal to list it names
     * @return the walk
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal with {@code PACK_UNREADABLE} when the tree cannot be
     *     listed
     */
    static Walk walk(Path directory, String packName) {
        WorkMeter.count(StoreWork.TREE_WALK);
        List<String> regular = new ArrayList<>();
        List<String> links = new ArrayList<>();
        List<String> special = new ArrayList<>();
        try {
            Path root = directory.toRealPath();
            Files.walkFileTree(root, new FileCollector(root, regular, links, special));
        } catch (IOException | UncheckedIOException e) {
            throw unlistable(packName, e);
        }
        Collections.sort(regular);
        Collections.sort(links);
        Collections.sort(special);
        return new Walk(regular, links, special);
    }

    /**
     * The files of one kind in a pack.
     *
     * @param packDir the pack directory
     * @param kind the kind
     * @return the pack-relative, {@code /}-separated paths, in {@link String} order
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal with {@code PACK_UNREADABLE} when the directory cannot
     *     be listed
     */
    static List<String> files(Path packDir, ArtifactKind kind) {
        return listing(packDir).files(kind);
    }

    /**
     * The asset files of a pack: every file the {@value #ASSET_PAYLOAD} payload rule classifies, whether or not a
     * sidecar names it. A {@code README.md} under {@code assets/} is excluded by the table and is not one.
     *
     * @param packDir the pack directory
     * @return the pack-relative paths (each starts with {@code assets/}), in {@link String} order
     */
    static List<String> assetFiles(Path packDir) {
        return listing(packDir).assetFiles();
    }

    /**
     * The templates of a pack: every file under its top-level {@code templates/} or a mission type's
     * {@code missions/<type>/templates/} that a {@code template} payload rule classifies (ADR-0044).
     *
     * @param packDir the pack directory
     * @return the pack-relative paths, in {@link String} order
     */
    static List<String> templates(Path packDir) {
        return listing(packDir).templates();
    }

    /**
     * Everything the fingerprint digests for a pack: {@code pack.yaml}, the files of every bound kind, the
     * root graph shards, {@code drg/fragment.yaml}, the asset files, the templates, the presets, {@code README.md}, the
     * manifest and {@code policy.yaml}.
     *
     * @param packDir the pack directory
     * @return the pack-relative paths, in digest order
     */
    static List<String> digested(Path packDir) {
        return digested(packDir, Set.copyOf(KindBindings.kinds()));
    }

    /**
     * The digested files when only {@code kinds} are loaded, which is how an omission of a kind is planted.
     *
     * @param packDir the pack directory
     * @param kinds the loaded kinds to include
     * @return the pack-relative paths: {@code pack.yaml} when a regular file; the files of each kind in declaration
     *     order; the root {@code *.graph.yaml} regular files by name; {@code drg/fragment.yaml} when a regular file;
     *     the asset files; the templates; the presets; {@code README.md} when a regular file; {@code pack-manifest.yaml}
     *     when a regular file; {@code policy.yaml} when a regular file; the retired files. None of those is a bound kind, and they are always included.
     */
    static List<String> digested(Path packDir, Set<ArtifactKind> kinds) {
        return digested(packDir, kinds, nameOf(normalized(packDir)), PackFileKind.bundled());
    }

    /**
     * The digested files when {@code table} classifies in place of the bundled one: the inspector passes its table, and
     * any table may stand in, one without the retired section included (#194).
     *
     * @param packDir the pack directory
     * @param table the file-kind table
     * @return the pack-relative paths, in digest order
     */
    static List<String> digested(Path packDir, PackFileKind table) {
        return digested(packDir, Set.copyOf(KindBindings.kinds()), nameOf(normalized(packDir)), table);
    }

    /**
     * Everything the fingerprint digests for a configured pack, a refusal to list it naming {@code packName}.
     *
     * @param packDir the pack directory
     * @param packName the configured pack's name, which may differ from the directory's name
     * @return the pack-relative paths, in digest order
     */
    static List<String> digested(Path packDir, String packName) {
        return digested(packDir, Set.copyOf(KindBindings.kinds()), packName, PackFileKind.bundled());
    }

    private static List<String> digested(Path packDir, Set<ArtifactKind> kinds, String packName, PackFileKind table) {
        Path directory = normalized(packDir);
        return digested(directory, kinds, packName, loaded(directory, packName, table));
    }

    private static List<String> digested(Path directory, Set<ArtifactKind> kinds, String packName, Listing loaded) {
        List<String> out = new ArrayList<>();
        if (unlinkedFile(directory, PACK_YAML)) {
            out.add(PACK_YAML);
        }
        Set<String> listed = new HashSet<>(out);
        for (KindBinding<?, ?> binding : KindBindings.all()) {
            if (!kinds.contains(binding.kind())) {
                continue;
            }
            for (String file : loaded.files(binding.kind())) {
                out.add(file);
                listed.add(file);
                if (binding.hasCompanions()) {
                    for (String companion : companions(directory, file, binding, Companions.Rules.bundled())) {
                        if (listed.add(companion)) {
                            out.add(companion);
                        }
                    }
                }
            }
        }
        for (Path shard : rootShards(directory, packName)) {
            out.add(directory.relativize(shard).toString());
        }
        if (unlinkedFile(directory, FRAGMENT)) {
            out.add(FRAGMENT);
        }
        // Appended after every YAML input, so a pack without asset files or templates keeps its digest (NFR-002). No
        // companion is one of them (the companion rule refuses it, Companions.resolve), so each is listed once.
        out.addAll(loaded.assetFiles());
        out.addAll(loaded.templates());
        out.addAll(packLevelTail(directory, loaded));
        // After the manifest and the policy, in path order, so a pack without a retired file keeps its digest; a
        // refused file that is
        // read but not digested could change unseen (ADR-0039, ADR-0044 decision 6).
        out.addAll(loaded.refused().sequencedKeySet());
        return out;
    }

    /**
     * The pack-level files the digest ends with, after every other input, in one ordered step: the presets, in path
     * order, then the pack document ({@code README.md}, #260), then {@code pack-manifest.yaml} when it is a regular file
     * (ADR-0042 decision 9), then {@code policy.yaml} when it is a regular file (ADR-0063), so a lock edit moves the
     * fingerprint and a read cannot serve a stale level. A pack without them keeps its digest list (NFR-002). The document is digested by its
     * bytes, whatever the load makes of them, so a change to a {@code README.md} the load refuses still moves the
     * fingerprint; one that cannot be read refuses the digest, as any digested file does.
     */
    private static List<String> packLevelTail(Path directory, Listing loaded) {
        List<String> out = new ArrayList<>(loaded.presets());
        loaded.document().ifPresent(out::add);
        if (unlinkedFile(directory, MANIFEST)) {
            out.add(MANIFEST);
        }
        if (unlinkedFile(directory, PolicyYaml.FILE)) {
            out.add(PolicyYaml.FILE);
        }
        return out;
    }

    /**
     * The companions an artifact's file names that the companion rule allows and that read as text (ADR-0039), pack
     * relative. The names come from the binding itself ({@link KindBinding#companions}) on the store's own
     * schema-valid read of the file, so the digest and the load agree on them. The read is static, as the
     * classification and the store's id lookup already parse YAML statically: YAML is the store's one format, and the
     * digest's callers need no strategy. A file that does not read names none; the load reports it. A companion is
     * found by its text whatever its form ({@link Companions#locate}), so a Markdown companion whose structure the load
     * refuses is still digested and a change to it moves the fingerprint (#194).
     *
     * @param directory the pack directory, absolute and normalized
     * @param file the artifact's file, pack relative
     * @param binding the artifact's binding
     * @param rules the table that classifies companion paths; the bundled one for the fingerprint, a test's own
     * @return the companions' pack-relative paths, in the order the artifact names them
     */
    static <D> List<String> companions(Path directory, String file, KindBinding<D, ?> binding, Companions.Rules rules) {
        Optional<String> text = FilesystemPackStore.readText(directory.resolve(file));
        if (text.isEmpty() || !(COMPANION_READER.read(binding, text.get(), file) instanceof FileRead.Read<D> read)) {
            return List.of();
        }
        List<String> out = new ArrayList<>();
        for (KindBinding.Companion companion : binding.companions(read.value())) {
            if (Companions.locate(rules, directory, file, companion) instanceof Companions.Found found) {
                out.add(found.at().packRelative());
            }
        }
        return out;
    }

    /**
     * The graph shards in a pack's root directory: its {@code *.graph.yaml} regular files but a retired one, sorted by
     * the file name as a {@link String}, which is the same order on every OS. A shard that is a link is none (D6).
     *
     * @param directory the pack directory
     * @param packName the pack, named in a refusal
     * @return the shard paths
     */
    static List<Path> rootShards(Path directory, String packName) {
        String prefix = nameOf(directory) + "/";
        try (Stream<Path> files = Files.list(directory)) {
            return graphShards(files, packName, shard -> Files.isRegularFile(shard, LinkOption.NOFOLLOW_LINKS)).stream()
                    // A retired graph fragment is refused by name with the other retired files, never read as a shard.
                    .filter(shard -> !(PackFileKind.bundled().classify(prefix + shard.getFileName())
                            instanceof PackFileKind.RefusedByName))
                    .toList();
        } catch (IOException e) {
            throw unlistable(packName, e);
        }
    }

    /**
     * One walk of the pack, each file classified once: every bound kind's files grouped, the payload files, the
     * presets, the pack document and the retired files apart.
     */
    private static Listing loaded(Path directory, String packName, PackFileKind table) {
        return loaded(directory, table, regularFiles(directory, packName));
    }

    private static Listing loaded(Path directory, PackFileKind table, List<String> regularFiles) {
        // The classification globs are relative to the directory that holds the pack directories.
        String prefix = nameOf(directory) + "/";
        Map<ArtifactKind, List<String>> byKind = new EnumMap<>(ArtifactKind.class);
        List<String> assetFiles = new ArrayList<>();
        List<String> templates = new ArrayList<>();
        List<String> presets = new ArrayList<>();
        List<String> documents = new ArrayList<>();
        SequencedMap<String, PackFileKind.RefusedByName> refused = new LinkedHashMap<>();
        for (String file : regularFiles) {
            PackFileKind.Classification classification = table.classify(prefix + file);
            if (classification instanceof PackFileKind.RefusedByName byName) {
                refused.put(file, byName);
            }
            if (!(classification instanceof PackFileKind.Mapped mapped)) {
                continue;
            }
            // The rule's content form decides the store, never the path: a bytes file is held by its rule's kind.
            Optional<List<String>> holder = switch (mapped.contentForm()) {
                case BYTES -> Optional.of(bytesHolder(mapped.kind(), assetFiles, templates));
                case YAML -> yamlHolder(mapped, byKind, presets);
                case MARKDOWN -> markdownHolder(file, mapped, documents);
                case TEXT -> throw notStored(file, mapped.contentForm());
            };
            holder.ifPresent(files -> files.add(file));
        }
        // The rule matches only <pack>/README.md, so there is at most one.
        return new Listing(
                byKind, assetFiles, templates, presets, documents.stream().findFirst(), refused);
    }

    /** The list a {@code yaml} file joins: the presets, its bound kind's files, or none for an unbound kind. */
    private static Optional<List<String>> yamlHolder(
            PackFileKind.Mapped mapped, Map<ArtifactKind, List<String>> byKind, List<String> presets) {
        if (PresetFiles.KIND.equals(mapped.kind())) {
            // A pack-level file, not a bound kind: the pack holds its presets in their own slot (ADR-0042).
            return Optional.of(presets);
        }
        if (mapped.schema().isEmpty()) {
            return Optional.empty();
        }
        return KindBindings.bySchema(mapped.kind())
                .map(binding -> byKind.computeIfAbsent(binding.kind(), k -> new ArrayList<>()));
    }

    /**
     * The list a {@code markdown} file joins: none when it is a bound kind's companion (a toolguide's guide, #194; a
     * step enhancement's prompt fragment, #428), which its artifact holds and reads; the pack document's when it is
     * {@code README.md} (#260); any other {@code markdown} file fails loudly ({@link #notStored}).
     */
    private static Optional<List<String>> markdownHolder(
            String file, PackFileKind.Mapped mapped, List<String> documents) {
        if (KindBindings.isCompanionStructure(mapped.kind())) {
            return Optional.empty();
        }
        if (PackDocumentMarkdown.KIND.equals(mapped.kind())) {
            // A pack-level file, not a bound kind: the pack holds its document in its own slot (ADR-0042 decision 8).
            return Optional.of(documents);
        }
        throw notStored(file, mapped.contentForm());
    }

    /**
     * The failure for a file whose rule declares a form no store path reads: {@code markdown} is classified (the table
     * admits it, ADR-0040 as amended) but held only as a bound kind's companion (#194) or as the pack document (#260),
     * so any other file of it must neither reach a YAML reader nor be skipped unseen. A rule that adds a Markdown kind
     * wires its store path beside these.
     *
     * @param file the file, pack-relative
     * @param form the rule's content form, not {@code yaml} or {@code bytes}
     * @return the failure to throw
     */
    static IllegalStateException notStored(String file, ContentForm form) {
        String why = form == ContentForm.MARKDOWN
                ? "Markdown is read only as a companion or the pack document;"
                        + " this rule has no store path of its own yet"
                : "the store does not build that form";
        return new IllegalStateException("'" + file + "' is classified as content_form " + form.token() + ": " + why);
    }

    /**
     * The list a {@code bytes} file of {@code kind} joins. The table admits a {@code bytes} rule only of a kind in
     * {@link PackFileKind#BYTES_KINDS}, so any other kind is a table the store was not built for.
     */
    private static List<String> bytesHolder(String kind, List<String> assetFiles, List<String> templates) {
        return switch (kind) {
            case PackFileKind.ASSET_PAYLOAD -> assetFiles;
            case PackFileKind.TEMPLATE -> templates;
            default -> throw new IllegalStateException("a bytes file of kind '" + kind + "' has no place in the store");
        };
    }

    /**
     * The pack-relative, {@code /}-separated paths of every regular file, in {@link String} order. An
     * entry that vanishes while the tree is walked (the temp file of an atomic save, an editor's scratch file) is not
     * listed; any other failure to list refuses.
     *
     * <p>The walk starts at the directory's real path, so a pack root configured through a symbolic link is entered
     * (#174); {@link Files#walkFileTree} does not follow a start that is a link, and the pack would list as empty. A link
     * below the root is not listed: nothing reads through it (D6). The paths stay relative to the root, and the caller
     * classifies them under the configured directory's name, so the link changes neither.
     *
     * <p>Validate mode walks the pack too ({@code FileSystemPackInspector.yamlFiles}); it orders by path segment like
     * core's pathlib (#115), where this walk orders by {@link String}, the order the store has always loaded in; the two
     * differ on purpose.
     */
    private static List<String> regularFiles(Path directory, String packName) {
        return walk(directory, packName).regular();
    }

    /**
     * Collects the regular files that are not themselves links, the links apart, never followed, and the special files
     * apart, never opened (R-ad); an entry that is gone by the time it is visited is skipped.
     */
    private static final class FileCollector extends SimpleFileVisitor<Path> {
        private final Path root;
        private final List<String> found;
        private final List<String> links;
        private final List<String> special;

        FileCollector(Path root, List<String> found, List<String> links, List<String> special) {
            this.root = root;
            this.found = found;
            this.links = links;
            this.special = special;
        }

        @Override
        public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
            String relative = root.relativize(file)
                    .toString()
                    .replace(file.getFileSystem().getSeparator(), "/");
            // The walk does not follow links, so these are the entry's own attributes: a file link is a link, never a
            // regular file (D6), and nothing reads through it.
            if (attrs.isRegularFile()) {
                found.add(relative);
            }
            if (attrs.isSymbolicLink()) {
                links.add(relative);
            }
            // Neither a regular file, a directory nor a link: a FIFO, a socket or a device, which a read could block
            // on.
            if (attrs.isOther()) {
                special.add(relative);
            }
            return FileVisitResult.CONTINUE;
        }

        @Override
        public FileVisitResult visitFileFailed(Path file, IOException failure) throws IOException {
            if (failure instanceof NoSuchFileException && !file.equals(root)) {
                return FileVisitResult.CONTINUE;
            }
            throw failure;
        }

        @Override
        public FileVisitResult postVisitDirectory(Path dir, @Nullable IOException failure) throws IOException {
            if (failure instanceof NoSuchFileException && !dir.equals(root)) {
                return FileVisitResult.CONTINUE;
            }
            if (failure != null) {
                throw failure;
            }
            return FileVisitResult.CONTINUE;
        }
    }

    /**
     * The graph shards of a pack directory listing: its {@code *.graph.yaml} regular files, sorted by the file name as a
     * {@link String}.
     *
     * @param files the directory listing; reading it may fail with an {@link UncheckedIOException}
     * @param packName the pack the listing belongs to, named in a refusal
     * @param regularFile whether a listed path is a regular file
     * @return the shards, sorted
     * @throws CharterRefusal with {@code PACK_UNREADABLE} when reading the listing fails, as when opening it fails
     */
    static List<Path> graphShards(Stream<Path> files, String packName, Predicate<Path> regularFile) {
        try {
            return files.filter(p -> p.getFileName().toString().endsWith(".graph.yaml") && regularFile.test(p))
                    .sorted(Comparator.comparing((Path p) -> p.getFileName().toString()))
                    .toList();
        } catch (UncheckedIOException e) {
            // The JDK always sets the cause; the fallback only satisfies the nullness checker.
            throw unlistable(packName, Objects.<Exception>requireNonNullElse(e.getCause(), e));
        }
    }

    /**
     * Why a {@code bytes} file written at {@code packRelative} would not read back as a file of {@code kind}, or empty
     * when it would. One file has one owner, as for a companion ({@code Companions.resolve}): a template id or an asset
     * file path that another rule classifies (a {@code templates/x.tactic.yaml}, an excluded
     * {@code templates/plan-field-declaration.yaml}, a hidden file) is a pack inconsistency the write refuses.
     *
     * @param packDir the pack directory the file is written into
     * @param packRelative the file, pack-relative, normalized and {@code /}-separated
     * @param kind the {@code bytes} kind it is written as, one of {@link PackFileKind#BYTES_KINDS}
     * @return the reason, to follow the path in a refusal; empty when the file classifies back as {@code kind}
     */
    static Optional<String> notHeldAs(Path packDir, String packRelative, String kind) {
        String noun = ASSET_PAYLOAD.equals(kind) ? "an asset file" : "a " + kind;
        return switch (PackFileKind.bundled().classify(nameOf(normalized(packDir)) + "/" + packRelative)) {
            case PackFileKind.Mapped mapped
            when mapped.contentForm() == ContentForm.BYTES && mapped.kind().equals(kind) -> Optional.empty();
            case PackFileKind.Mapped mapped -> Optional.of("is a pack file of kind " + mapped.kind() + ", not " + noun);
            case PackFileKind.Excluded excluded ->
                Optional.of("is excluded by " + excluded.exclusionClass() + ", not " + noun);
            case PackFileKind.Retired retired -> Optional.of("is retired by " + retired.match() + ", not " + noun);
            case PackFileKind.CaseVariant variant ->
                Optional.of("is a case variant of " + variant.match() + "'s file, not " + noun);
            case PackFileKind.Unclassified unclassified -> Optional.of("is classified by no rule, not " + noun);
        };
    }

    /**
     * Whether a pack-relative path names a regular file the pack holds in its own right: no segment of it below the pack
     * directory is a symbolic link, so a probe of a known path ({@code pack.yaml}, the fragment, the manifest, the
     * policy file) never reads through a link, a linked parent directory included (D6). The pack directory itself may
     * be a link (#174).
     *
     * @param directory the pack directory
     * @param packRelative the path, relative to the pack directory and {@code /}-separated
     * @return true when a regular file stands there and no link leads to it
     */
    static boolean unlinkedFile(Path directory, String packRelative) {
        return !throughLink(directory, packRelative)
                && Files.isRegularFile(directory.resolve(packRelative), LinkOption.NOFOLLOW_LINKS);
    }

    /**
     * Whether a segment of a pack-relative path below the pack directory is a symbolic link, the last one included: a
     * path the link rule refuses (D6). The pack directory itself may be a link (#174).
     *
     * @param directory the pack directory
     * @param packRelative the path, relative to the pack directory and {@code /}-separated
     * @return true when a link stands on the path
     */
    static boolean throughLink(Path directory, String packRelative) {
        Path at = directory;
        for (String segment : packRelative.split("/", -1)) {
            at = at.resolve(segment);
            if (Files.isSymbolicLink(at)) {
                return true;
            }
        }
        return false;
    }

    /**
     * The bytes of a pack-relative file the pack holds in its own right ({@link #unlinkedFile}), opened without following
     * a link, so a read never goes through one (D6); empty when no such file stands there.
     *
     * @param directory the pack directory
     * @param packRelative the path, relative to the pack directory and {@code /}-separated
     * @return the bytes, or empty
     * @throws IOException when the file cannot be read
     */
    static Optional<byte[]> unlinkedBytes(Path directory, String packRelative) throws IOException {
        if (!unlinkedFile(directory, packRelative)) {
            return Optional.empty();
        }
        return Optional.of(noFollowBytes(directory.resolve(packRelative)));
    }

    /**
     * Whether a special file stands at {@code file} (R-ad): neither a regular file, a directory nor a link, asked without
     * following a link and without opening it.
     *
     * @param file the path
     * @return true for a FIFO, a socket or a device; false for anything else, or nothing
     */
    static boolean special(Path file) {
        try {
            return Files.readAttributes(file, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS)
                    .isOther();
        } catch (IOException absent) {
            return false;
        }
    }

    /**
     * The one read of a pack file's bytes (D6): the file is opened without following a link at it
     * ({@link LinkOption#NOFOLLOW_LINKS}, {@code O_NOFOLLOW} on POSIX), so a file a walk listed and that was swapped
     * for a link before the read is refused, never read through. The refusal is {@link LinkedFile}, worded as the link
     * rule words it ({@link LinkRules#LINKED}). Every read of a file of a pack tree goes through here.
     *
     * @param file the file
     * @return its bytes
     * @throws LinkedFile when a symbolic link stands at {@code file}
     * @throws IOException when the file cannot be read
     */
    static byte[] noFollowBytes(Path file) throws IOException {
        try (InputStream in = Files.newInputStream(file, LinkOption.NOFOLLOW_LINKS)) {
            return in.readAllBytes();
        } catch (IOException failure) {
            // The open's failure names no link (a bare ELOOP on Linux): ask what stands there.
            if (Files.isSymbolicLink(file)) {
                throw new LinkedFile(file, failure);
            }
            throw failure;
        }
    }

    /**
     * A pack file's text, read as {@link #noFollowBytes} reads its bytes and decoded as strict UTF-8, as
     * {@link Files#readString(Path)} decodes it: a malformed sequence is refused, never replaced.
     *
     * @param file the file
     * @return its text
     * @throws LinkedFile when a symbolic link stands at {@code file}
     * @throws IOException when the file cannot be read, or its bytes are not UTF-8
     */
    static String noFollowText(Path file) throws IOException {
        return StandardCharsets.UTF_8
                .newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(noFollowBytes(file)))
                .toString();
    }

    /**
     * A read that found a symbolic link where it opened a pack file (D6): refused, never followed. Its message is
     * {@code <file>: }{@value LinkRules#LINKED}, the link rule's words.
     */
    static final class LinkedFile extends FileSystemException {
        private static final long serialVersionUID = 1L;

        LinkedFile(Path file, Throwable cause) {
            super(file.toString(), null, LinkRules.LINKED);
            initCause(cause);
        }
    }

    static CharterRefusal unlistable(String packName, Exception cause) {
        return new CharterRefusal(RefusalCode.PACK_UNREADABLE, "pack " + packName + " cannot be listed", cause);
    }

    private static Path normalized(Path packDir) {
        return packDir.toAbsolutePath().normalize();
    }

    private static String nameOf(Path directory) {
        return String.valueOf(directory.getFileName());
    }
}
