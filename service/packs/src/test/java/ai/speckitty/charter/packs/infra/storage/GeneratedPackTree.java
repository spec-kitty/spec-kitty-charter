package ai.speckitty.charter.packs.infra.storage;

import ai.speckitty.charter.kernel.domain.PackLevel;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * A seeded generator of small pack trees whose expected verdicts are written down here, from the generator's own
 * grammar. It never asks {@code PackFileKind} or {@code PackFileSet} what a path is: that would make the test that
 * compares the service against these sets circular.
 *
 * <p>The name-shape table. Every planted path has exactly one verdict:
 *
 * <table>
 * <caption>Name shapes and their verdicts</caption>
 * <tr><th>Shape</th><th>Verdict</th></tr>
 * <tr><td>{@code <stem>.<kind>.yaml}, depth 0-3, kind in tactic, directive, styleguide, toolguide, paradigm,
 *     agent, glossary, skill, procedure, asset</td><td>loaded</td></tr>
 * <tr><td>an asset sidecar of a loaded shape names a payload {@code assets/<dirs><stem>.bin}, planted with it</td>
 *     <td>payload</td></tr>
 * <tr><td>{@code assets/<dirs><stem>.bin.asset.yaml} beside its payload {@code assets/<dirs><stem>.bin}</td>
 *     <td>loaded, payload</td></tr>
 * <tr><td>{@code <dirs><stem>.asset.yaml} whose payload does not exist: digested, refused by the load</td>
 *     <td>loaded (refused)</td></tr>
 * <tr><td>a sidecar-less {@code assets/<dirs><stem>.config.yaml}; a nested {@code assets/a/b/<stem>.png}</td>
 *     <td>payload</td></tr>
 * <tr><td>a top-level template {@code templates/<dirs><stem>.md}</td><td>payload</td></tr>
 * <tr><td>a preset {@code presets/<stem>.yaml} (#195): refused by the load when malformed or its id is not its
 *     stem</td><td>loaded</td></tr>
 * <tr><td>root {@code pack-manifest.yaml} (#195)</td><td>manifest: digested, not loaded by the store</td></tr>
 * <tr><td>root {@code README.md} (#260), one in five with a carriage return</td><td>loaded (a refused one is a
 *     violation); digested</td></tr>
 * <tr><td>root {@code pack.md} (#451)</td><td>retired: refused by name by the load; digested</td></tr>
 * <tr><td>root {@code org-charter.yaml} (#431)</td><td>retired: refused by name by the load; digested</td></tr>
 * <tr><td>nested {@code sub/pack.md} (#260)</td><td>decoy: not a retired file, not the pack document</td></tr>
 * <tr><td>{@code .<stem>.<kind>.yaml}, a hidden stem</td><td>loaded</td></tr>
 * <tr><td>{@code .h/<stem>.<kind>.yaml}, a hidden directory</td><td>loaded</td></tr>
 * <tr><td>{@code presets/<stem>.<kind>.yaml} (the kind's rule comes before the preset rule, and the first match wins;
 *     {@code PackFileKindTest} pins it)</td><td>loaded</td></tr>
 * <tr><td>{@code <stem>.config.<kind>.yaml}</td><td>loaded</td></tr>
 * <tr><td>a file symlink inside the pack to an external valid tactic</td><td>decoy: a link is never read through, and
 *     the storage rules refuse it (D6, #597)</td></tr>
 * <tr><td>root {@code a.graph.yaml}, hidden root {@code .b.graph.yaml}, {@code drg/fragment.yaml}</td>
 *     <td>graph input</td></tr>
 * <tr><td>root {@code mission_type.graph.yaml}, part of the row of each valid mission type: the {@code requires} edge
 *     from the type to its step (FR-011)</td><td>graph input</td></tr>
 * <tr><td>{@code x.tactic.yml}, {@code x.tactic.YAML}, {@code x.TACTIC.yaml}, {@code x.tactic.yaml.bak},
 *     {@code x.tactic.config.yaml}</td><td>decoy</td></tr>
 * <tr><td>{@code notes.yaml}, {@code sub/r.yaml}</td><td>decoy</td></tr>
 * <tr><td>{@code assets/<dirs>README.md}; a mission template {@code missions/m/templates/<stem>.md}; a
 *     payload-like {@code <dirs><stem>.png} outside {@code assets/}</td><td>decoy</td></tr>
 * <tr><td>{@code sub/charter.yaml}, nested {@code sub/pack.yaml}</td>
 *     <td>decoy</td></tr>
 * <tr><td>nested {@code sub/y.graph.yaml}, nested {@code sub/drg/fragment.yaml}</td><td>decoy</td></tr>
 * <tr><td>a directory named {@code d.tactic.yaml}</td><td>decoy (not a file)</td></tr>
 * <tr><td>a directory symlink to an external directory that holds a valid tactic</td><td>decoy</td></tr>
 * </table>
 *
 * <p>A pack's configured root takes one of three forms ({@link RootForm}): the pack directory itself, the directory
 * written as {@code <dir>/.}, or a symbolic link at {@code <home>/<directory name>} to the real directory, which lives
 * elsewhere under another name (#174). Every form loads and digests the same files: the link is followed at the root
 * only, so a directory link inside the pack stays a decoy, and the files are classified under the configured name, not
 * the real directory's.
 *
 * <p>Directory names that are both a files rule and an exclusion ({@code mission_types}, {@code missions},
 * {@code actions}) are kept out of the alphabet, so a verdict never depends on which rule comes first; so are
 * {@code assets} and {@code templates}, which only the payload shapes plant.
 */
final class GeneratedPackTree {

    /** What the service must do with a planted path. */
    enum Verdict {
        /** A pack file the load reads. */
        LOADED,
        /** A declared graph input: digested, never loaded. */
        GRAPH_INPUT,
        /** An asset file or a template: digested and read as bytes. */
        PAYLOAD,
        /** The pack manifest (#195): digested; the store never loads it, the whole-pack seam reads it. */
        MANIFEST,
        /** A file of a retired family (#451): refused by name by the load, digested in the tail. */
        RETIRED,
        /** A file or directory the service neither loads nor digests. */
        DECOY
    }

    /** How a pack's root is configured. */
    enum RootForm {
        /** The pack directory, absolute and normalized. */
        DIRECTORY,
        /** The pack directory written as {@code <dir>/.}. */
        DOT_SUFFIX,
        /** A symbolic link to the real pack directory, which has another name (#174). */
        SYMLINK
    }

    /** The loaded kinds, spelled as the file names spell them. */
    enum Kind {
        TACTIC("tactic", "t-"),
        DIRECTIVE("directive", "D-"),
        STYLEGUIDE("styleguide", "s-"),
        TOOLGUIDE("toolguide", "tg-"),
        PARADIGM("paradigm", "p-"),
        AGENT_PROFILE("agent", "ap-"),
        GLOSSARY("glossary", "gp-"),
        SKILL("skill", "sk-"),
        PROCEDURE("procedure", "pr-"),
        MISSION_TYPE("mission-type", "mt-"),
        GUARD("guard", "g-"),
        LIFECYCLE("lifecycle", "lc-"),
        STEP_ENHANCEMENT("step-enhancement", "se-"),
        ROUTING_CATALOG("routing-catalog", "rc-"),
        ANTI_PATTERN("anti-pattern", "an-"),
        // The asset stays last: randomKind(false) leaves it out by dropping the last kind.
        ASSET("asset", "a-");

        private final String token;
        private final String idPrefix;

        Kind(String token, String idPrefix) {
            this.token = token;
            this.idPrefix = idPrefix;
        }

        String token() {
            return token;
        }
    }

    /** The rows of the name-shape table. */
    enum Shape {
        LOADED_PLAIN(Verdict.LOADED),
        LOADED_HIDDEN_STEM(Verdict.LOADED),
        LOADED_HIDDEN_DIR(Verdict.LOADED),
        LOADED_PRESETS(Verdict.LOADED),
        LOADED_CONFIG_STEM(Verdict.LOADED),
        DECOY_FILE_SYMLINK(Verdict.DECOY),
        GRAPH_ROOT(Verdict.GRAPH_INPUT),
        GRAPH_HIDDEN_ROOT(Verdict.GRAPH_INPUT),
        GRAPH_FRAGMENT(Verdict.GRAPH_INPUT),
        ASSET_WITH_PAYLOAD(Verdict.LOADED),
        ASSET_WITHOUT_PAYLOAD(Verdict.LOADED),
        PAYLOAD_UNNAMED(Verdict.PAYLOAD),
        PAYLOAD_NESTED(Verdict.PAYLOAD),
        TEMPLATE_TOP(Verdict.PAYLOAD),
        TEMPLATE_MISSION(Verdict.PAYLOAD),
        PRESET(Verdict.LOADED),
        PACK_DOCUMENT(Verdict.LOADED),
        MANIFEST(Verdict.MANIFEST),
        RETIRED_PACK_DOCUMENT(Verdict.RETIRED),
        RETIRED_ORG_CHARTER(Verdict.RETIRED),
        DECOY_YML(Verdict.DECOY),
        DECOY_UPPER_EXTENSION(Verdict.DECOY),
        DECOY_UPPER_KIND(Verdict.DECOY),
        DECOY_BAK(Verdict.DECOY),
        DECOY_KIND_THEN_CONFIG(Verdict.DECOY),
        DECOY_NOTES(Verdict.DECOY),
        DECOY_SUB_R(Verdict.DECOY),
        DECOY_ASSETS_README(Verdict.DECOY),
        DECOY_ASSETS_HIDDEN(Verdict.DECOY),
        DECOY_TEMPLATES_HIDDEN(Verdict.DECOY),
        DECOY_MISSION_TEMPLATE(Verdict.DECOY),
        DECOY_PAYLOAD_OUTSIDE_ASSETS(Verdict.DECOY),
        DECOY_SUB_CHARTER(Verdict.DECOY),
        DECOY_SUB_PACK(Verdict.DECOY),
        DECOY_SUB_PACK_DOCUMENT(Verdict.DECOY),
        DECOY_NESTED_SHARD(Verdict.DECOY),
        DECOY_NESTED_FRAGMENT(Verdict.DECOY),
        DECOY_TACTIC_DIRECTORY(Verdict.DECOY),
        DECOY_DIRECTORY_SYMLINK(Verdict.DECOY);

        private final Verdict verdict;

        Shape(Verdict verdict) {
            this.verdict = verdict;
        }

        Verdict verdict() {
            return verdict;
        }
    }

    /** The shapes whose path is made from a fresh stem, so a new one can be added at any time. */
    static final List<Shape> STEM_SHAPES = List.of(
            Shape.LOADED_PLAIN,
            Shape.LOADED_HIDDEN_STEM,
            Shape.LOADED_HIDDEN_DIR,
            Shape.LOADED_PRESETS,
            Shape.LOADED_CONFIG_STEM,
            Shape.DECOY_YML,
            Shape.DECOY_UPPER_EXTENSION,
            Shape.DECOY_UPPER_KIND,
            Shape.DECOY_BAK,
            Shape.DECOY_KIND_THEN_CONFIG,
            Shape.ASSET_WITHOUT_PAYLOAD,
            Shape.PAYLOAD_UNNAMED,
            Shape.PAYLOAD_NESTED,
            Shape.TEMPLATE_TOP,
            Shape.TEMPLATE_MISSION,
            Shape.PRESET,
            Shape.DECOY_MISSION_TEMPLATE,
            Shape.DECOY_PAYLOAD_OUTSIDE_ASSETS,
            Shape.DECOY_ASSETS_HIDDEN,
            Shape.DECOY_TEMPLATES_HIDDEN);

    private static final List<String> DIRECTORIES = List.of("a", "b", "c", "sub", "d-1", "drg");
    private static final String DECOY_CONTENT = "a: 1\n";
    private static final String MALFORMED = "id: [\n";
    /** The guide a valid toolguide names, titled as {@link #contentOf} titles the toolguide. */
    private static final String TOOLGUIDE_GUIDE = "# T\n\n## Overview\n\nO\n";
    /** The fragment a valid step enhancement names: plain Markdown, no frontmatter, no marker. */
    private static final String ENHANCEMENT_FRAGMENT = "Fill the slot.\n";
    /** Payload bytes no text codec keeps: a PNG signature, a NUL, CR/LF pairs and no final newline. */
    private static final byte[] PAYLOAD_BYTES = {
        (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1a, '\n', 0, (byte) 0xff, '\r', '\n', 'x'
    };

    private static final int LATE_COUNTER = 1_000_000;
    /** The root graph document that links each valid mission type to its step (FR-011). */
    private static final String MISSION_TYPE_LINKS = "mission_type.graph.yaml";

    private static final String PACK_YAML = packYaml();

    /**
     * One planted path.
     *
     * @param path the path relative to the pack directory, with forward slashes
     * @param verdict what the service must do with it
     * @param kind the loaded kind, or null when the file is not loaded as a kind
     * @param id the planted element id, or null when the store must refuse the file (malformed content, an asset
     *     sidecar whose payload does not exist) or the file is not loaded as a kind
     * @param file where the file is on disk (through the link, for a symlink)
     * @param target the external file a symlink points to, or null
     */
    record Planted(
            String path,
            Verdict verdict,
            @Nullable Kind kind,
            @Nullable String id,
            Path file,
            @Nullable Path target) {
        boolean valid() {
            return id != null;
        }
    }

    /**
     * A file the digest test appends to.
     *
     * @param label the relative path, or the external path of a link target, for the failure message
     * @param file the file to append to
     * @param digested whether the service must digest it
     */
    record Target(String label, Path file, boolean digested) {}

    /** One generated pack. */
    static final class Pack {
        private final String name;
        private final String directoryName;
        private final Path directory;
        private final RootForm rootForm;
        private final PackLocation location;
        private final Map<String, Planted> planted = new LinkedHashMap<>();
        private final List<Target> externalDecoys = new ArrayList<>();
        private final List<String> missionTypeLinks = new ArrayList<>();

        private Pack(String name, String directoryName, Path directory, RootForm rootForm) {
            this.name = name;
            this.directoryName = directoryName;
            this.directory = directory;
            this.rootForm = rootForm;
            Path configuredRoot = rootForm == RootForm.DOT_SUFFIX ? directory.resolve(".") : directory;
            this.location = new PackLocation(name, PackLevel.ORG, configuredRoot);
        }

        /** The name the pack is configured under. */
        String name() {
            return name;
        }

        /** The name of the pack directory, which the store addresses the pack by. */
        String directoryName() {
            return directoryName;
        }

        /** The pack directory, absolute and normalized; the link, for a {@link RootForm#SYMLINK} root. */
        Path directory() {
            return directory;
        }

        /** How the pack's root is configured. */
        RootForm rootForm() {
            return rootForm;
        }

        /** The configured location; its root takes the pack's {@link #rootForm()}. */
        PackLocation location() {
            return location;
        }

        /** Every planted path of the pack, in planting order. */
        Map<String, Planted> planted() {
            return planted;
        }

        /** The relative paths of the planted files of one verdict. */
        Set<String> paths(Verdict verdict) {
            Set<String> out = new LinkedHashSet<>();
            planted.values().stream().filter(p -> p.verdict() == verdict).forEach(p -> out.add(p.path()));
            return out;
        }

        /** The relative paths of the planted files of one loaded kind. */
        Set<String> paths(Kind kind) {
            Set<String> out = new LinkedHashSet<>();
            planted.values().stream().filter(p -> p.kind() == kind).forEach(p -> out.add(p.path()));
            return out;
        }

        /** Every regular file the digest test appends to, with whether the service must digest it. */
        List<Target> targets() {
            List<Target> out = new ArrayList<>();
            out.add(new Target("pack.yaml", directory.resolve("pack.yaml"), true));
            for (Planted p : planted.values()) {
                if (Files.isRegularFile(p.file())) {
                    out.add(new Target(p.path(), p.file(), p.verdict() != Verdict.DECOY));
                }
                Path target = p.target();
                if (target != null) {
                    out.add(new Target(p.path() + " -> " + target.getFileName(), target, true));
                }
            }
            out.addAll(externalDecoys);
            return out;
        }
    }

    private final long seed;
    private final int index;
    private final List<Pack> packs = new ArrayList<>();
    private final Set<Shape> shapes = EnumSet.noneOf(Shape.class);
    private final Set<RootForm> rootForms = EnumSet.noneOf(RootForm.class);
    private final Path home;
    private Random random;
    private int counter;

    private GeneratedPackTree(long seed, int index, Path home) {
        this.seed = seed;
        this.index = index;
        this.home = home;
        this.random = new Random(seed);
    }

    /**
     * Generates one tree of 1-3 packs.
     *
     * @param seed the tree's own seed
     * @param index the tree's number, for failure messages
     * @param home an empty directory the tree is written under
     * @param exhaustive whether every shape of the table is planted in every pack
     * @return the tree
     * @throws IOException when a file cannot be written
     */
    static GeneratedPackTree generate(long seed, int index, Path home, boolean exhaustive) throws IOException {
        GeneratedPackTree tree = new GeneratedPackTree(seed, index, home);
        int count = exhaustive ? 3 : tree.packCount();
        for (int i = 0; i < count; i++) {
            tree.packs.add(tree.plantPack(i, exhaustive));
        }
        return tree;
    }

    /** Smaller trees are likelier (60% one pack, 25% two, 15% three): a run of 200 trees stays fast. */
    private int packCount() {
        int roll = random.nextInt(20);
        return roll < 12 ? 1 : roll < 17 ? 2 : 3;
    }

    long seed() {
        return seed;
    }

    int index() {
        return index;
    }

    List<Pack> packs() {
        return packs;
    }

    /** The shapes that were planted in this tree. */
    Set<Shape> shapes() {
        return shapes;
    }

    /** The root forms of this tree's packs. */
    Set<RootForm> rootForms() {
        return rootForms;
    }

    /** The configured locations, in pack order. */
    List<PackLocation> locations() {
        return packs.stream().map(Pack::location).toList();
    }

    /** The directory that holds the pack directories. */
    Path home() {
        return home;
    }

    // ---- planting ------------------------------------------------------------------------------------------------

    private Pack plantPack(int i, boolean exhaustive) throws IOException {
        String directoryName = "pk" + i + (random.nextBoolean() ? "-x" : "");
        Path directory = home.resolve(directoryName).toAbsolutePath().normalize();
        String name = (random.nextBoolean() || (exhaustive && i == 0)) ? "cfg-" + directoryName : directoryName;
        RootForm rootForm = rootForm(i, exhaustive);
        if (rootForm == RootForm.SYMLINK) {
            // The real directory has another name: the files are classified under the configured one (#174). No rule
            // of the bundled table tells the two apart at a pack root, so this keeps the names apart, it proves no
            // more.
            Path real = home.resolve("linked-roots").resolve("real-" + directoryName);
            Files.createDirectories(real);
            Files.createSymbolicLink(directory, real);
        } else {
            Files.createDirectories(directory);
        }
        rootForms.add(rootForm);
        Pack pack = new Pack(name, directoryName, directory, rootForm);
        Files.writeString(directory.resolve("pack.yaml"), PACK_YAML, StandardCharsets.UTF_8);
        for (Kind kind : Kind.values()) {
            plantLoaded(pack, Shape.LOADED_PLAIN, kind);
        }
        for (Shape shape : Shape.values()) {
            int copies = copiesOf(shape, exhaustive);
            for (int c = 0; c < copies; c++) {
                plant(pack, shape);
            }
        }
        return pack;
    }

    /**
     * The form of a pack's root: in the exhaustive tree, {@code <dir>/.} for the first pack and a link for the second;
     * otherwise {@code <dir>/.} one time in four and a link one time in eight.
     */
    private RootForm rootForm(int i, boolean exhaustive) {
        if (exhaustive && i < 2) {
            return i == 0 ? RootForm.DOT_SUFFIX : RootForm.SYMLINK;
        }
        int roll = random.nextInt(8);
        return roll < 2 ? RootForm.DOT_SUFFIX : roll == 2 ? RootForm.SYMLINK : RootForm.DIRECTORY;
    }

    /** How many files of a shape one pack gets: small packs keep 200 trees fast, the table is covered across trees. */
    private int copiesOf(Shape shape, boolean exhaustive) {
        if (exhaustive) {
            return 1;
        }
        return switch (shape) {
            case GRAPH_ROOT, GRAPH_HIDDEN_ROOT, GRAPH_FRAGMENT -> chance(1, 2);
            case LOADED_PLAIN -> chance(1, 4);
            case LOADED_HIDDEN_STEM, LOADED_HIDDEN_DIR, LOADED_PRESETS, LOADED_CONFIG_STEM, DECOY_FILE_SYMLINK ->
                chance(1, 5);
            default -> chance(1, 10);
        };
    }

    private int chance(int in, int of) {
        return random.nextInt(of) < in ? 1 : 0;
    }

    /** Plants one file or directory of the shape; a fixed-path shape that is already there is left alone. */
    private void plant(Pack pack, Shape shape) throws IOException {
        switch (shape) {
            case LOADED_PLAIN, LOADED_HIDDEN_STEM, LOADED_HIDDEN_DIR, LOADED_PRESETS, LOADED_CONFIG_STEM ->
                plantLoaded(pack, shape, randomKind(true));
            case DECOY_FILE_SYMLINK -> plantSymlink(pack);
            case PRESET -> plantPreset(pack);
            case PACK_DOCUMENT -> plantPackDocument(pack);
            case ASSET_WITH_PAYLOAD -> plantAssetBesideItsPayload(pack);
            case ASSET_WITHOUT_PAYLOAD -> plantSidecarWithoutPayload(pack);
            case DECOY_TACTIC_DIRECTORY -> plantDirectory(pack);
            case DECOY_DIRECTORY_SYMLINK -> plantDirectorySymlink(pack);
            default -> plantFile(pack, shape);
        }
    }

    /**
     * Adds one new file to a pack, for the "a new file appears" check. The shape and the name depend only on the tree's
     * seed and the pack, so a failure replays.
     *
     * @param pack the pack to add to
     * @return the planted file
     * @throws IOException when the file cannot be written
     */
    Planted addFile(Pack pack) throws IOException {
        random = new Random(seed * 31 + pack.name().hashCode());
        counter = LATE_COUNTER;
        Shape shape = STEM_SHAPES.get(random.nextInt(STEM_SHAPES.size()));
        if (shape == Shape.ASSET_WITHOUT_PAYLOAD) {
            return plantSidecarWithoutPayload(pack);
        }
        if (shape == Shape.PRESET) {
            return plantPreset(pack);
        }
        // A late file is one file: an asset with its payload would leave the payload behind when it is removed.
        return shape.verdict() == Verdict.LOADED ? plantLoaded(pack, shape, randomKind(false)) : plantFile(pack, shape);
    }

    private Kind randomKind(boolean withAsset) {
        int kinds = Kind.values().length - (withAsset ? 0 : 1);
        return Kind.values()[random.nextInt(kinds)];
    }

    private Planted plantLoaded(Pack pack, Shape shape, Kind wanted) throws IOException {
        int n = ++counter;
        Kind kind = plantedKind(shape, wanted);
        String stem = stemIsId(kind) ? idOf(kind, n) : "e" + n;
        String path = switch (kind) {
            case MISSION_TYPE -> "missions/" + stem + "/" + stem + ".mission-type.yaml";
            case GUARD -> "guards/" + stem + ".guard.yaml";
            case LIFECYCLE -> "lifecycles/" + stem + ".lifecycle.yaml";
            case GLOSSARY -> "glossaries/" + stem + ".glossary.yaml";
            case STEP_ENHANCEMENT -> "missions/t" + n + "/enhancements/" + stem + ".step-enhancement.yaml";
            case ROUTING_CATALOG -> "routing_catalogs/" + stem + ".routing-catalog.yaml";
            case ANTI_PATTERN -> "anti_patterns/" + stem + ".anti-pattern.yaml";
            default -> loadedPath(shape, stem, kind);
        };
        boolean valid =
                pack.paths(kind).stream().map(pack.planted::get).noneMatch(Planted::valid) || random.nextInt(5) != 0;
        String id = idOf(kind, n);
        String content = valid ? validContent(pack, shape, kind, stem, id) : MALFORMED;
        Path file = write(pack, path, content);
        if (valid) {
            plantCompanion(file, kind, id);
            if (kind == Kind.MISSION_TYPE && n < LATE_COUNTER) {
                linkMissionType(pack, id);
            }
        }
        Planted planted = new Planted(path, Verdict.LOADED, kind, valid ? id : null, file, null);
        remember(pack, shape, planted);
        return planted;
    }

    /** The kind planted for a wanted one: a tactic stands in where the wanted kind cannot sit in the shape. */
    private static Kind plantedKind(Shape shape, Kind wanted) {
        // A procedure's id is its file stem (ADR-0043 S1), and the id cannot hold a dot: a procedure is planted under
        // its id, and never in a shape whose stem holds a dot (a hidden or a config stem), where a tactic stands in.
        boolean dottedStem = shape == Shape.LOADED_HIDDEN_STEM || shape == Shape.LOADED_CONFIG_STEM;
        // A mission type sits at missions/<id>/<id>.mission-type.yaml (ADR-0044), a guard at guards/<id>.guard.yaml
        // and a lifecycle at lifecycles/<id>.lifecycle.yaml (ADR-0054, ADR-0050): each is planted there in the plain
        // shape, and a tactic stands in for it in every other shape.
        // A step enhancement sits at missions/<type>/enhancements/<id>.step-enhancement.yaml (ADR-0066), its fragment
        // beside it, a glossary context at glossaries/<id>.glossary.yaml (ADR-0049), a routing catalog at
        // routing_catalogs/<id>.routing-catalog.yaml (ADR-0080) and an anti-pattern at
        // anti_patterns/<id>.anti-pattern.yaml (ADR-0052 decision 8).
        boolean placed = wanted == Kind.MISSION_TYPE
                || wanted == Kind.GUARD
                || wanted == Kind.LIFECYCLE
                || wanted == Kind.STEP_ENHANCEMENT
                || wanted == Kind.GLOSSARY
                || wanted == Kind.ROUTING_CATALOG
                || wanted == Kind.ANTI_PATTERN;
        return (wanted == Kind.PROCEDURE && dottedStem) || (placed && shape != Shape.LOADED_PLAIN)
                ? Kind.TACTIC
                : wanted;
    }

    private static boolean stemIsId(Kind kind) {
        return kind == Kind.PROCEDURE
                || kind == Kind.MISSION_TYPE
                || kind == Kind.GUARD
                || kind == Kind.LIFECYCLE
                || kind == Kind.STEP_ENHANCEMENT
                || kind == Kind.GLOSSARY
                || kind == Kind.ROUTING_CATALOG
                || kind == Kind.ANTI_PATTERN;
    }

    /** A valid file's content; an asset's sidecar names the payload planted with it. */
    private String validContent(Pack pack, Shape shape, Kind kind, String stem, String id) throws IOException {
        if (kind != Kind.ASSET) {
            return contentOf(kind, id);
        }
        String payload = directories(2) + stem + ".bin";
        plantPayload(pack, shape, PackFileSet.ASSETS + payload);
        return sidecar(id, payload);
    }

    /** A valid file's companion, beside it, if its kind has one; part of the file's row, not a shape of its own. */
    private static void plantCompanion(Path file, Kind kind, String id) throws IOException {
        if (kind == Kind.TOOLGUIDE) {
            // A toolguide's guide companion (#194).
            Files.writeString(file.resolveSibling(id + ".guide.md"), TOOLGUIDE_GUIDE, StandardCharsets.UTF_8);
        } else if (kind == Kind.STEP_ENHANCEMENT) {
            // The enhancement's fragment companion (ADR-0066). The plant holds no enhances edge: one tree holds no
            // base pack to qualify a target with, and the digest oracle reads files, not edges. It is LOADED for
            // listing purposes only: under the edge rules a registration or load would refuse it (EDGE_COUNT), so the
            // verdict says it is listed and digested, not that the pack it sits in would register.
            Files.writeString(
                    file.resolveSibling(id + ".prompt-fragment.md"), ENHANCEMENT_FRAGMENT, StandardCharsets.UTF_8);
        }
    }

    /**
     * Links a valid mission type to its one step {@code s} (FR-011): the {@code requires} edge joins the pack's root
     * {@code mission_type.graph.yaml}, a graph input planted with the first type. A late file is removed again after
     * the digest check, so a late type is not linked: its edge would stay behind and change the baseline.
     */
    private void linkMissionType(Pack pack, String id) throws IOException {
        pack.missionTypeLinks.add(
                "- {source: 'mission_type:" + id + "', target: 'action:" + id + "/s', relation: requires}\n");
        String path = MISSION_TYPE_LINKS;
        Path file = write(
                pack,
                path,
                "schema_version: '1.0'\ngenerated_at: STATIC\nnodes: []\nedges:\n"
                        + String.join("", pack.missionTypeLinks));
        pack.planted.put(path, new Planted(path, Verdict.GRAPH_INPUT, null, null, file, null));
    }

    /**
     * A preset at {@code presets/<stem>.yaml} (#195): no kind, its id the stem. One in five is refused by the load,
     * half of those malformed and half declaring an id that is not the stem.
     */
    private Planted plantPreset(Pack pack) throws IOException {
        int n = ++counter;
        String stem = "e" + n;
        String path = "presets/" + stem + ".yaml";
        boolean valid = random.nextInt(5) != 0;
        String content = valid ? preset(stem) : random.nextBoolean() ? MALFORMED : preset("x" + n);
        Path file = write(pack, path, content);
        Planted planted = new Planted(path, Verdict.LOADED, null, valid ? stem : null, file, null);
        remember(pack, Shape.PRESET, planted);
        return planted;
    }

    /**
     * The pack document (#260), {@code README.md} at the pack root, loaded into its own slot; one in five refused by the
     * Markdown codec (a carriage return), which the load reports and the digest still covers. Planted once per pack.
     */
    private void plantPackDocument(Pack pack) throws IOException {
        String path = PackDocumentMarkdown.FILE;
        if (Files.exists(pack.directory().resolve(path), LinkOption.NOFOLLOW_LINKS)) {
            return;
        }
        boolean valid = random.nextInt(5) != 0;
        Path file = write(pack, path, valid ? "# P\n\nThe pack.\n" : "# P\r\n\r\nThe pack.\r\n");
        remember(pack, Shape.PACK_DOCUMENT, new Planted(path, Verdict.LOADED, null, valid ? path : null, file, null));
    }

    private static String preset(String id) {
        return "schema_version: '1.0'\nid: " + id + "\ndescription: D\nactivated_tactics:\n  - id: t\n";
    }

    /** A sidecar and its payload side by side under {@code assets/}, the way the open packs lay them out. */
    private void plantAssetBesideItsPayload(Pack pack) throws IOException {
        int n = ++counter;
        String payload = directories(2) + "e" + n + ".bin";
        String id = idOf(Kind.ASSET, n);
        plantPayload(pack, Shape.ASSET_WITH_PAYLOAD, PackFileSet.ASSETS + payload);
        String path = PackFileSet.ASSETS + payload + ".asset.yaml";
        Path file = write(pack, path, sidecar(id, payload));
        remember(pack, Shape.ASSET_WITH_PAYLOAD, new Planted(path, Verdict.LOADED, Kind.ASSET, id, file, null));
    }

    /** A valid sidecar whose payload does not exist: digested like any sidecar, refused by the load (no id). */
    private Planted plantSidecarWithoutPayload(Pack pack) throws IOException {
        int n = ++counter;
        String path = directories(2) + "e" + n + ".asset.yaml";
        Path file = write(pack, path, sidecar(idOf(Kind.ASSET, n), "missing/e" + n + ".bin"));
        Planted planted = new Planted(path, Verdict.LOADED, Kind.ASSET, null, file, null);
        remember(pack, Shape.ASSET_WITHOUT_PAYLOAD, planted);
        return planted;
    }

    private void plantPayload(Pack pack, Shape shape, String path) throws IOException {
        Path file = pack.directory().resolve(path);
        Files.createDirectories(file.getParent());
        Files.write(file, PAYLOAD_BYTES);
        remember(pack, shape, new Planted(path, Verdict.PAYLOAD, null, null, file, null));
    }

    private static String sidecar(String id, String payload) {
        return "id: " + id + "\nmime: application/octet-stream\npath: " + payload + "\n";
    }

    private String loadedPath(Shape shape, String stem, Kind kind) {
        String leaf = stem + "." + kind.token() + ".yaml";
        return switch (shape) {
            case LOADED_HIDDEN_STEM -> directories(3) + "." + leaf;
            case LOADED_HIDDEN_DIR -> ".h/" + directories(2) + leaf;
            case LOADED_PRESETS -> "presets/" + leaf;
            case LOADED_CONFIG_STEM -> directories(2) + stem + ".config." + kind.token() + ".yaml";
            default -> directories(3) + leaf;
        };
    }

    private void plantSymlink(Pack pack) throws IOException {
        int n = ++counter;
        String id = idOf(Kind.TACTIC, n);
        Path target = external(pack, "link-target-" + n + ".yaml");
        Files.writeString(target, contentOf(Kind.TACTIC, id), StandardCharsets.UTF_8);
        String path = directories(1) + "l" + n + ".tactic.yaml";
        Path link = pack.directory().resolve(path);
        Files.createDirectories(link.getParent());
        Files.createSymbolicLink(link, target);
        // A link is never read through (D6): neither the link nor its target is loaded or digested.
        pack.externalDecoys.add(new Target(path + " -> " + target.getFileName(), target, false));
        remember(pack, Shape.DECOY_FILE_SYMLINK, new Planted(path, Verdict.DECOY, null, null, link, null));
    }

    private void plantDirectory(Pack pack) throws IOException {
        Files.createDirectories(pack.directory().resolve("d.tactic.yaml"));
        remember(
                pack,
                Shape.DECOY_TACTIC_DIRECTORY,
                new Planted(
                        "d.tactic.yaml",
                        Verdict.DECOY,
                        null,
                        null,
                        pack.directory().resolve("d.tactic.yaml"),
                        null));
    }

    private void plantDirectorySymlink(Pack pack) throws IOException {
        Path outside = external(pack, "linked-directory");
        Files.createDirectories(outside);
        Path file = outside.resolve("v.tactic.yaml");
        Files.writeString(file, contentOf(Kind.TACTIC, "t-linked"), StandardCharsets.UTF_8);
        Path link = pack.directory().resolve("linkdir");
        Files.createSymbolicLink(link, outside);
        pack.externalDecoys.add(new Target("linkdir/v.tactic.yaml (external)", file, false));
        remember(pack, Shape.DECOY_DIRECTORY_SYMLINK, new Planted("linkdir", Verdict.DECOY, null, null, link, null));
    }

    private Planted plantFile(Pack pack, Shape shape) throws IOException {
        counter++;
        String path = decoyPath(shape, "e" + counter);
        Path file = pack.directory().resolve(path);
        if (Files.exists(file, LinkOption.NOFOLLOW_LINKS)) {
            return pack.planted.get(path);
        }
        if (shape.verdict() == Verdict.PAYLOAD) {
            Files.createDirectories(file.getParent());
            Files.write(file, PAYLOAD_BYTES);
        } else {
            write(pack, path, DECOY_CONTENT);
        }
        Planted planted = new Planted(path, shape.verdict(), null, null, file, null);
        remember(pack, shape, planted);
        return planted;
    }

    private String decoyPath(Shape shape, String stem) {
        return switch (shape) {
            case GRAPH_ROOT,
                    GRAPH_HIDDEN_ROOT,
                    GRAPH_FRAGMENT,
                    MANIFEST,
                    RETIRED_PACK_DOCUMENT,
                    RETIRED_ORG_CHARTER,
                    DECOY_NOTES,
                    DECOY_SUB_R,
                    DECOY_SUB_CHARTER,
                    DECOY_SUB_PACK,
                    DECOY_SUB_PACK_DOCUMENT,
                    DECOY_NESTED_SHARD,
                    DECOY_NESTED_FRAGMENT -> fixedDecoyPath(shape);
            case DECOY_YML,
                    DECOY_UPPER_EXTENSION,
                    DECOY_UPPER_KIND,
                    DECOY_BAK,
                    DECOY_KIND_THEN_CONFIG,
                    DECOY_PAYLOAD_OUTSIDE_ASSETS -> directories(2) + stem + decoySuffix(shape);
            default -> payloadPath(shape, stem);
        };
    }

    /** The path of a shape planted at one fixed place. */
    private static String fixedDecoyPath(Shape shape) {
        return switch (shape) {
            case GRAPH_ROOT -> "a.graph.yaml";
            case GRAPH_HIDDEN_ROOT -> ".b.graph.yaml";
            case GRAPH_FRAGMENT -> "drg/fragment.yaml";
            case MANIFEST -> PackFileSet.MANIFEST;
            case RETIRED_PACK_DOCUMENT -> "pack.md";
            case RETIRED_ORG_CHARTER -> "org-charter.yaml";
            case DECOY_NOTES -> "notes.yaml";
            case DECOY_SUB_R -> "sub/r.yaml";
            case DECOY_SUB_CHARTER -> "sub/charter.yaml";
            case DECOY_SUB_PACK -> "sub/pack.yaml";
            case DECOY_SUB_PACK_DOCUMENT -> "sub/pack.md";
            case DECOY_NESTED_SHARD -> "sub/y.graph.yaml";
            case DECOY_NESTED_FRAGMENT -> "sub/drg/fragment.yaml";
            default -> throw new IllegalArgumentException(shape + " has no file path");
        };
    }

    /** What follows the stem of a decoy planted under zero to two directories outside the payload roots. */
    private static String decoySuffix(Shape shape) {
        return switch (shape) {
            case DECOY_YML -> ".tactic.yml";
            case DECOY_UPPER_EXTENSION -> ".tactic.YAML";
            case DECOY_UPPER_KIND -> ".TACTIC.yaml";
            case DECOY_BAK -> ".tactic.yaml.bak";
            case DECOY_KIND_THEN_CONFIG -> ".tactic.config.yaml";
            case DECOY_PAYLOAD_OUTSIDE_ASSETS -> ".png";
            default -> throw new IllegalArgumentException(shape + " has no file path");
        };
    }

    /** The path of a shape planted under the payload roots, or a mission's templates. */
    private String payloadPath(Shape shape, String stem) {
        return switch (shape) {
            case PAYLOAD_UNNAMED -> PackFileSet.ASSETS + directories(2) + stem + ".config.yaml";
            case PAYLOAD_NESTED -> PackFileSet.ASSETS + "a/b/" + stem + ".png";
            case TEMPLATE_TOP -> PackFileSet.TEMPLATES + directories(2) + stem + ".md";
            case DECOY_ASSETS_README -> PackFileSet.ASSETS + directories(1) + "README.md";
            // The store's own temporary file, left behind by a write that was cut off, and a .gitkeep.
            case DECOY_ASSETS_HIDDEN -> PackFileSet.ASSETS + directories(2) + ".pack-write-" + stem + ".tmp";
            case DECOY_TEMPLATES_HIDDEN -> PackFileSet.TEMPLATES + directories(2) + "." + stem;
            // A mission type's template is a template payload (#194, ADR-0044); without a type directory it is no file.
            case TEMPLATE_MISSION -> "missions/m/templates/" + directories(1) + stem + ".md";
            case DECOY_MISSION_TEMPLATE -> "missions/templates/" + stem + ".md";
            default -> throw new IllegalArgumentException(shape + " has no file path");
        };
    }

    private void remember(Pack pack, Shape shape, Planted planted) {
        pack.planted.put(planted.path(), planted);
        shapes.add(shape);
    }

    private Path write(Pack pack, String path, String content) throws IOException {
        Path file = pack.directory().resolve(path);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content, StandardCharsets.UTF_8);
        return file;
    }

    private Path external(Pack pack, String name) throws IOException {
        Path directory = home.resolve("external").resolve(pack.directoryName());
        Files.createDirectories(directory);
        return directory.resolve(name);
    }

    /** Zero to {@code max} directory segments, each with a trailing slash. */
    private String directories(int max) {
        StringBuilder out = new StringBuilder();
        int depth = random.nextInt(max + 1);
        for (int i = 0; i < depth; i++) {
            out.append(DIRECTORIES.get(random.nextInt(DIRECTORIES.size()))).append('/');
        }
        return out.toString();
    }

    // ---- content -------------------------------------------------------------------------------------------------

    private static String idOf(Kind kind, int n) {
        return kind.idPrefix + n;
    }

    private static String contentOf(Kind kind, String id) {
        return switch (kind) {
            case TACTIC, DIRECTIVE, STYLEGUIDE, TOOLGUIDE, PARADIGM, AGENT_PROFILE, GLOSSARY, SKILL ->
                doctrineContentOf(kind, id);
            case PROCEDURE, MISSION_TYPE, GUARD, LIFECYCLE, STEP_ENHANCEMENT -> missionContentOf(kind, id);
            case ROUTING_CATALOG ->
                "id: " + id
                        + "\ngenerated_at: '2026-11-18T00:00:00Z'\ntask_types:\n  - id: t\n    title: T\nmodels:\n  - id: m\n"
                        + "    provider: P\n    task_fit:\n      - task_type: t\n        score: 1\n    cost:\n"
                        + "      tier: low\nrouting_policy:\n  objective: balanced\n  weights: {quality: 1, cost: 0,"
                        + " risk: 0, latency: 0}\nsources:\n  - name: N\n    url: U\n    access_method: manual\n"
                        + "    snapshot_at: S\n";
            case ANTI_PATTERN ->
                "schema_version: '1.0'\nid: " + id + "\ntitle: T\ndescription: D\nseverity: smell\nbad_example: B\n";
            case ASSET -> throw new IllegalArgumentException("an asset sidecar is planted with its payload");
        };
    }

    private static String doctrineContentOf(Kind kind, String id) {
        return switch (kind) {
            case TACTIC -> "id: " + id + "\nschema_version: '1.0'\nname: N\nsteps:\n  - title: S\n";
            case DIRECTIVE -> "id: " + id + "\nschema_version: '1.0'\ntitle: T\nintent: I\nenforcement: advisory\n";
            case STYLEGUIDE ->
                "id: " + id
                        + "\nschema_version: '1.0'\ntitle: T\nscope: code\nprinciples: [{name: p, description: p.}]\n";
            case TOOLGUIDE ->
                "id: " + id + "\nschema_version: '1.0'\ntool: T\ntitle: T\nguide_path: " + id
                        + ".guide.md\nsummary: S\n";
            case PARADIGM -> "id: " + id + "\nschema_version: '1.0'\nname: N\nsummary: S\n";
            case AGENT_PROFILE ->
                "profile-id: " + id + "\nname: N\nrole: r\npurpose: P\nspecialization:\n  primary-focus: F\n";
            case GLOSSARY ->
                "schema_version: '1.0'\nid: " + id
                        + "\nname: N\ndescription: D\nterms:\n  - id: s\n    name: S\n    definition: D\n    status: active\n";
            // A wrapper skill names no companion, so the tree plants the skill file alone.
            case SKILL ->
                "id: " + id
                        + "\nschema_version: '1.0'\ntitle: T\ndescription: D\nform: wrapper\nexpands_to:\n  consumer_command: x\n";
            default -> throw new IllegalArgumentException(kind + " is not a doctrine kind");
        };
    }

    private static String missionContentOf(Kind kind, String id) {
        return switch (kind) {
            case PROCEDURE ->
                "schema_version: '1.0'\nid: " + id
                        + "\ntitle: T\ndescription: D\nentry_condition: E\nexit_condition: X\nsteps:\n  - title: S\n";
            case MISSION_TYPE ->
                "schema_version: '1.0'\nid: " + id + "\ntitle: T\ndescription: D\nsteps:\n  - id: s\n    title: S\n";
            // A built-in guard names no asset, so the tree plants the guard file alone.
            case GUARD ->
                "schema_version: '1.0'\nid: " + id
                        + "\ntitle: T\ninterface: guard/1\nimplemented_by: builtin:review-ref\n";
            case LIFECYCLE ->
                "schema_version: '1.0'\nid: " + id + "\ntitle: T\ninitial: a\nstates:\n  - id: a\n    title: A\n"
                        + "  - id: b\n    title: B\n    terminal: true\ntransitions:\n  - from: a\n    to: b\n";
            case STEP_ENHANCEMENT ->
                "schema_version: '1.0'\nid: " + id + "\nprompt_fragments:\n  - slot: spdd:slot\n    path: " + id
                        + ".prompt-fragment.md\n";
            default -> throw new IllegalArgumentException(kind + " is not a mission kind");
        };
    }

    private static String packYaml() {
        try (InputStream in = GeneratedPackTree.class.getResourceAsStream("/roundtrip-fixtures/pack-a/pack.yaml")) {
            if (in == null) {
                throw new IllegalStateException("the pack-a fixture is missing");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
