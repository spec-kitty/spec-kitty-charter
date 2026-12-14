package ai.speckitty.charter.packs.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.NodeKind;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.domain.Urn;
import ai.speckitty.charter.packs.application.ClosureQueries;
import ai.speckitty.charter.packs.application.ClosureView;
import ai.speckitty.charter.packs.application.ConsistentRead;
import ai.speckitty.charter.packs.application.OfferingReadService;
import ai.speckitty.charter.packs.domain.ConfiguredPack;
import ai.speckitty.charter.packs.domain.InForceRequest;
import ai.speckitty.charter.packs.domain.NodeAttribution;
import ai.speckitty.charter.packs.domain.PackContents.FileRead;
import ai.speckitty.charter.packs.domain.PackNodeRepository;
import ai.speckitty.charter.packs.domain.PackRepository;
import ai.speckitty.charter.packs.examples.ExamplePacks;
import ai.speckitty.charter.packs.infra.storage.GraphDocumentReader.Shape;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * One parse of a pack's graph documents serves both the entity and its node (#769): the effective item read and an
 * {@code include=body} batch read each holding pack's graph documents once, inside the one verified read, and the
 * combined load answers an unreadable graph document as {@code declared} does while the entity still assembles.
 */
@DisplayName("One parse of a pack's graph documents serves the entity and its node (#769)")
class SingleGraphParseTest {

    private static final String D1 = "sha256:" + "1".repeat(64);
    private static final String D2 = "sha256:" + "2".repeat(64);
    private static final Urn STYLEGUIDE = new Urn(NodeKind.STYLEGUIDE, "boring-code-review");

    @TempDir
    Path host;

    private Path pack;
    private final AtomicInteger graphParses = new AtomicInteger();
    private final AtomicReference<Runnable> onGraphParse = new AtomicReference<>(() -> {});
    private final AtomicReference<String> digest = new AtomicReference<>(D1);
    private DomainRepositoryService store;
    private PackIdentifier id;

    @BeforeEach
    void setUp() {
        pack = ExamplePacks.copyOf(ExamplePacks.BUILT_IN, host);
        PackLocation location =
                new PackLocation(ExamplePacks.BUILT_IN, ExamplePacks.level(ExamplePacks.BUILT_IN), pack);
        store = new DomainRepositoryService(() -> List.of(location), new CountingStrategy());
        id = store.configured().getFirst().id();
    }

    private ClosureView view() {
        ConsistentRead read = new ConsistentRead(digest::get);
        OfferingReadService offering = new OfferingReadService(store, store, store, read);
        ClosureView view = new ClosureQueries(offering, store, read, store, store)
                .snapshot(store.configured().stream().map(ConfiguredPack::id).toList());
        view.merged();
        return view;
    }

    /** The graph documents one read of the pack parses: what {@code declared} reads. */
    private int oneParse() {
        int before = graphParses.get();
        store.declared(id, PackNodeRepository.Unreadable.REFUSES);
        return graphParses.get() - before;
    }

    @Test
    void theEffectiveItemReadParsesTheWinnersGraphDocumentsOnce() {
        ClosureView view = view();
        int one = oneParse();
        assertThat(one).as("the pack has graph documents").isPositive();
        int before = graphParses.get();

        ClosureView.EffectiveArtifactView effective = view.effectiveArtifact(
                        ArtifactKind.STYLEGUIDE,
                        STYLEGUIDE.id(),
                        0,
                        view.inForce(InForceRequest.selecting(Set.of(STYLEGUIDE))))
                .orElseThrow();

        assertThat(graphParses.get() - before)
                .as("one parse serves the entity and its node")
                .isEqualTo(one);
        assertThat(effective.artifact().localId()).isEqualTo(STYLEGUIDE.id());
        assertThat(effective.node())
                .isEqualTo(new NodeAttribution(
                        Optional.of("styleguides/boring-code-review.styleguide.yaml"),
                        List.of("review", "simplicity")));
    }

    @Test
    void anIncludeBodyBatchParsesEachHoldingPacksGraphDocumentsOnce() {
        ClosureView view = view();
        int one = oneParse();
        Urn directive = new Urn(NodeKind.DIRECTIVE, "DIRECTIVE_001");
        int before = graphParses.get();

        var found = view.winningEntities(List.of(STYLEGUIDE, directive), true);

        assertThat(found).containsOnlyKeys(STYLEGUIDE, directive);
        assertThat(found.get(STYLEGUIDE).node().provenance()).isPresent();
        assertThat(graphParses.get() - before)
                .as("one parse of the one holding pack for the batch")
                .isEqualTo(one);
    }

    @Test
    void aBatchWithoutTheNodesParsesOneLoadAndNoSecondReadForNodes() {
        ClosureView view = view();
        int one = oneParse();
        int before = graphParses.get();

        var found = view.winningEntities(List.of(STYLEGUIDE), false);

        assertThat(found.get(STYLEGUIDE).node()).isEqualTo(NodeAttribution.NONE);
        assertThat(graphParses.get() - before)
                .as("the entity load's own parse, none for the nodes")
                .isEqualTo(one);
    }

    @Test
    void aShardChangeBetweenTheSharedParseAndTheCheckAnswersStaleInput() {
        ClosureView view = view();
        onGraphParse.set(() -> digest.set(D2));

        assertThatThrownBy(() -> view.effectiveArtifact(
                        ArtifactKind.STYLEGUIDE,
                        STYLEGUIDE.id(),
                        0,
                        view.inForce(InForceRequest.selecting(Set.of(STYLEGUIDE)))))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refused -> assertThat(refused.code()).isEqualTo(RefusalCode.STALE_INPUT));
    }

    @Test
    void anUnreadableShardRefusesOrIsNamedAndTheEntityStillAssembles() throws IOException {
        Files.writeString(pack.resolve("zz-broken.graph.yaml"), "nodes: [valid\n", StandardCharsets.UTF_8);

        assertThatThrownBy(() -> store.loadDeclared(id, PackNodeRepository.Unreadable.REFUSES))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refused -> assertThat(refused.code()).isEqualTo(RefusalCode.PACK_UNREADABLE));
        int before = graphParses.get();
        PackRepository.Loaded loaded = store.loadDeclared(id, PackNodeRepository.Unreadable.DECLARES_NOTHING);

        assertThat(graphParses.get() - before).isEqualTo(oneParseLenient());
        assertThat(loaded.declarations().unreadable()).containsExactly("zz-broken.graph.yaml");
        assertThat(loaded.declarations()).isEqualTo(store.declared(id, PackNodeRepository.Unreadable.DECLARES_NOTHING));
        assertThat(loaded.pack().artifacts(ArtifactKind.STYLEGUIDE))
                .as("the lenient entity load still assembles")
                .isNotEmpty()
                .hasSameSizeAs(store.load(id).artifacts(ArtifactKind.STYLEGUIDE));
    }

    private int oneParseLenient() {
        int before = graphParses.get();
        store.declared(id, PackNodeRepository.Unreadable.DECLARES_NOTHING);
        return graphParses.get() - before;
    }

    @Test
    void aFragmentNodeStillDeclaresNothingThroughTheCombinedLoad() throws IOException {
        Files.createDirectories(pack.resolve("drg"));
        Files.writeString(pack.resolve("drg/fragment.yaml"), """
                nodes:
                - id: FRAGMENT_ONLY
                  kind: directives
                edges: []
                """, StandardCharsets.UTF_8);

        PackRepository.Loaded loaded = store.loadDeclared(id, PackNodeRepository.Unreadable.REFUSES);

        assertThat(loaded.declarations().nodes()).doesNotContainKey(new Urn(NodeKind.DIRECTIVE, "FRAGMENT_ONLY"));
        assertThat(loaded.declarations()).isEqualTo(store.declared(id, PackNodeRepository.Unreadable.REFUSES));
        assertThat(loaded.declarations().of(STYLEGUIDE).provenance()).isPresent();
    }

    /** The YAML strategy, counting each graph document it parses. */
    private final class CountingStrategy implements SerializationStrategy {

        private final YamlSerializationStrategy yaml = new YamlSerializationStrategy();

        @Override
        public <D> String write(KindBinding<D, ?> kind, D dso) {
            return yaml.write(kind, dso);
        }

        @Override
        public <D> FileRead<D> read(KindBinding<D, ?> kind, String text, String file) {
            return yaml.read(kind, text, file);
        }

        @Override
        public String writeDescriptor(PackDescriptorDso descriptor) {
            return yaml.writeDescriptor(descriptor);
        }

        @Override
        public FileRead<PackDescriptorDso> readDescriptor(String text) {
            return yaml.readDescriptor(text);
        }

        @Override
        public String writeGraph(GraphDocument document) {
            return yaml.writeGraph(document);
        }

        @Override
        public FileRead<GraphDocument> readGraph(String text, Shape shape, String file) {
            graphParses.incrementAndGet();
            onGraphParse.get().run();
            return yaml.readGraph(text, shape, file);
        }

        @Override
        public String writePreset(PresetDso preset) {
            return yaml.writePreset(preset);
        }

        @Override
        public FileRead<PresetDso> readPreset(String text, String file) {
            return yaml.readPreset(text, file);
        }

        @Override
        public String writeManifest(PackManifestDso manifest) {
            return yaml.writeManifest(manifest);
        }

        @Override
        public FileRead<PackManifestDso> readManifest(String text, String file) {
            return yaml.readManifest(text, file);
        }
    }
}
